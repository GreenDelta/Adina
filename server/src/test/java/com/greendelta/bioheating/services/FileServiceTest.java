package com.greendelta.bioheating.services;

import com.greendelta.bioheating.config.DataDir;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

public class FileServiceTest {

	private Path dataDir;
	private Path workDir;
	private FileService service;

	@BeforeEach
	public void setup() throws IOException {
		dataDir = Files.createTempDirectory("bioheating-file-service");
		var dir = new DataDir(dataDir.toString());
		workDir = dir.uploads();
		service = new FileService(dir);
	}

	@AfterEach
	public void cleanup() throws IOException {
		try (var files = Files.list(workDir)) {
			for (var file : files.toList()) {
				Files.deleteIfExists(file);
			}
		}
		Files.deleteIfExists(workDir);
		Files.deleteIfExists(dataDir);
	}

	@Test
	public void testSaveUploads() throws IOException {
		var direct = new MockMultipartFile(
			"file",
			"direct.gml",
			"application/gml+xml",
			"<direct />".getBytes(StandardCharsets.UTF_8)
		);
		var zip = new MockMultipartFile(
			"file",
			"citygml.zip",
			"application/zip",
			zipOf(Map.of(
				"nested/building-a.xml", "<a />",
				"building-b.gml", "<b />",
				"building-c.citygml", "<c />",
				"buildings.xlsx", "xlsx-data",
				"readme.txt", "not a model",
				".DS_Store", "not a model",
				"__MACOSX/._building-b.gml", "not a model"
			))
		);

		var result = service.saveUploads(new MockMultipartFile[]{direct, zip}, -1);

		assertFalse(result.isError());
		var files = result.value();
		assertEquals(5, files.size());
		var contents = files.stream()
			.map(file -> {
				try {
					return Files.readString(file.toPath());
				} catch (IOException e) {
					throw new RuntimeException(e);
				}
			})
			.collect(Collectors.toSet());
		assertEquals(
			Set.of("<direct />", "<a />", "<b />", "<c />", "xlsx-data"),
			contents
		);
		assertTrue(files.stream().anyMatch(file -> file.getName().endsWith(".gml")));
		assertTrue(files.stream().anyMatch(file -> file.getName().endsWith(".xml")));
		assertTrue(files.stream()
			.anyMatch(file -> file.getName().endsWith(".citygml")));
		assertTrue(files.stream()
			.anyMatch(file -> file.getName().endsWith(".xlsx")));

		for (var file : files) {
			Files.deleteIfExists(file.toPath());
		}
	}

	@Test
	public void testZipWithUnsupportedEntriesOnly() throws IOException {
		var zip = new MockMultipartFile(
			"file",
			"docs.zip",
			"application/zip",
			zipOf(Map.of(
				"readme.txt", "hello",
				"notes.md", "# notes",
				"__MACOSX/._readme.txt", "not a model"
			))
		);

		var result = service.saveUploads(new MockMultipartFile[]{zip}, -1);

		assertFalse(result.isError());
		assertTrue(result.value().isEmpty());
	}

	@Test
	public void testUploadSizeLimit() throws IOException {
		var file = new MockMultipartFile(
			"file", "a.gml", "application/gml+xml", new byte[100]);

		// exactly the limit is fine
		var ok = service.saveUploads(new MockMultipartFile[]{file}, 100);
		assertFalse(ok.isError());
		assertEquals(100, Files.size(ok.value().getFirst().toPath()));
		Files.delete(ok.value().getFirst().toPath());

		var tooLarge = service.saveUploads(new MockMultipartFile[]{file}, 99);
		assertEquals(ErrorCode.UPLOAD_TOO_LARGE, tooLarge.error());
		assertWorkDirIsEmpty();

		// the limit is for all files of an upload together
		var both = service.saveUploads(new MockMultipartFile[]{file, file}, 150);
		assertEquals(ErrorCode.UPLOAD_TOO_LARGE, both.error());
		assertWorkDirIsEmpty();
	}

	@Test
	public void testUploadSizeLimitOfExtractedZip() throws IOException {
		// highly compressible content: the archive is much smaller than
		// its extracted files
		var content = "a".repeat(100_000);
		var bytes = zipOf(Map.of(
			"a.gml", content,
			"b.gml", content,
			"readme.txt", content));
		assertTrue(bytes.length < 10_000);
		var zip = new MockMultipartFile(
			"file", "citygml.zip", "application/zip", bytes);

		var tooLarge = service.saveUploads(new MockMultipartFile[]{zip}, 150_000);
		assertEquals(ErrorCode.UPLOAD_TOO_LARGE, tooLarge.error());
		assertWorkDirIsEmpty();

		// skipped entries do not count
		var ok = service.saveUploads(new MockMultipartFile[]{zip}, 200_000);
		assertFalse(ok.isError());
		assertEquals(2, ok.value().size());
	}

	private void assertWorkDirIsEmpty() throws IOException {
		try (var files = Files.list(workDir)) {
			assertEquals(0, files.count());
		}
	}

	private byte[] zipOf(Map<String, String> entries) throws IOException {
		try (var bytes = new ByteArrayOutputStream();
			 var zip = new ZipOutputStream(bytes)) {
			for (var entry : entries.entrySet()) {
				zip.putNextEntry(new ZipEntry(entry.getKey()));
				zip.write(entry.getValue().getBytes(StandardCharsets.UTF_8));
				zip.closeEntry();
			}
			zip.finish();
			return bytes.toByteArray();
		}
	}
}
