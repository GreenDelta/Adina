package com.greendelta.bioheating.services;

import com.greendelta.bioheating.config.DataDir;
import com.greendelta.bioheating.io.ImportFileType;
import com.greendelta.bioheating.services.ErrorCode.Coded;
import org.openlca.commons.Res;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;
import java.util.zip.ZipInputStream;

@Service
public class FileService {

	private final Path workDir;

	public FileService(DataDir dataDir) {
		workDir = dataDir.uploads();
	}

	/// Saves the uploaded files in the work directory. Note that multi-part files
	/// are deleted when a request finishes, so this needs to be done within the
	/// respective request thread. `maxBytes` is the maximum size of all saved
	/// files together; for ZIP archives, this is the size of the extracted
	/// files. A negative value means that there is no limit.
	public Coded<List<File>> saveUploads(MultipartFile[] uploads, long maxBytes) {
		if (uploads == null) {
			return ErrorCode.UPLOAD_FAILED.fail("No upload files provided");
		}

		var files = new ArrayList<File>();
		var budget = new Budget(maxBytes);
		try {

			for (var u : uploads) {
				if (u == null || u.isEmpty()) continue;

				boolean saved;
				if ("zip".equals(extensionOf(u.getOriginalFilename()))) {
					saved = extractZip(u, files, budget);
				} else {
					try (var stream = u.getInputStream()) {
						var ext = extensionOf(u.getOriginalFilename());
						saved = save(stream, ext, files, budget);
					}
				}

				if (!saved) {
					delete(files);
					return ErrorCode.UPLOAD_TOO_LARGE.fail(
						"The upload is larger than " + maxBytes + " bytes");
				}
			}

			return Coded.ok(files);
		} catch (Exception e) {
			delete(files);
			return ErrorCode.UPLOAD_FAILED.fail(
				"Failed to save upload files: " + e.getMessage());
		}
	}

	/// Saves the content of the stream in a new file of the work directory and
	/// returns `false` when the size limit is reached before the content is
	/// completely saved. The file is added to the given list before it is
	/// written, so that it can be deleted when saving it fails.
	private boolean save(
		InputStream stream, String ext, List<File> files, Budget budget
	) throws IOException {
		var path = workDir.resolve(UUID.randomUUID() + "." + ext);
		files.add(path.toFile());
		try (var out = Files.newOutputStream(path)) {
			var buffer = new byte[8192];
			int n;
			while ((n = stream.read(buffer)) >= 0) {
				if (!budget.take(n)) return false;
				out.write(buffer, 0, n);
			}
		}
		return true;
	}

	/// The remaining number of bytes that can be saved for a request.
	private static class Budget {

		private final boolean isLimited;
		private long remaining;

		Budget(long maxBytes) {
			this.isLimited = maxBytes >= 0;
			this.remaining = maxBytes;
		}

		/// Takes the given number of bytes from the budget and returns `false`
		/// when there are not enough bytes left.
		boolean take(int bytes) {
			if (!isLimited)
				return true;
			remaining -= bytes;
			return remaining >= 0;
		}
	}

	/// Calls the given function on the provided files and deletes them afterward.
	public <T> Res<T> useFiles(
		List<File> files, Function<List<File>, Res<T>> fn
	) {
		if (files == null || files.isEmpty() || fn == null) {
			return Res.error("No files or file handler provided");
		}
		try {
			return fn.apply(files);
		} catch (CodedException e) {
			throw e;
		} catch (Exception e) {
			return Res.error("Failed to process files", e);
		} finally {
			delete(files);
		}
	}

	public void delete(List<File> files) {
		for (var file : files) {
			drop(file.toPath());
		}
	}

	public <T> Res<T> withTempFile(String extension, Function<File, Res<T>> fn) {
		var file = workDir.resolve(UUID.randomUUID() + extension);
		try {
			return fn.apply(file.toFile());
		} catch (Exception e) {
			return Res.error("failed to call function on file", e);
		} finally {
			drop(file);
		}
	}

	private void drop(Path file) {
		try {
			Files.delete(file);
		} catch (Exception e) {
			LoggerFactory.getLogger(getClass()).error(
				"failed to delete file in work dir",
				e
			);
		}
	}

	/// Extracts the supported files of the ZIP archive into the work directory
	/// and returns `false` when the size limit is reached.
	private boolean extractZip(
		MultipartFile upload, List<File> files, Budget budget) throws IOException {
		try (var stream = upload.getInputStream();
				 var zip = new ZipInputStream(stream)) {
			// `getNextEntry` closes the previous entry; we do not close the
			// entries ourselves because this would extract the rest of an entry
			// that is larger than the allowed size
			for (var e = zip.getNextEntry(); e != null; e = zip.getNextEntry()) {
				if (e.isDirectory()) continue;
				var name = e.getName();
				if (!ImportFileType.isSupported(name)) continue;
				if (!save(zip, extensionOf(name), files, budget)) return false;
			}
		}
		return true;
	}

	private String extensionOf(String fileName) {
		if (fileName == null) return "";
		var parts = fileName.toLowerCase().split("\\.");
		return parts.length > 1
			? parts[parts.length - 1].strip()
			: "";
	}

}
