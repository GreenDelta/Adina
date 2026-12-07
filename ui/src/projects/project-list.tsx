import React from "react";
import {
	Link,
	NavigateFunction,
	useLoaderData,
	useLocation,
	useNavigate,
} from "react-router-dom";
import { Trans, useTranslation } from "react-i18next";
import { ProjectInfo } from "../model";
import {
	AddIcon,
	CopyIcon,
	DeleteIcon,
	EditIcon,
} from "../components/icons";
import * as api from "../api";
import { FluidBreadcrumbRow } from "../components/navi";
import { TaskPanel } from "../components/tasks";
import errors from "../components/errors";

const LIST_URL = "/ui/projects";

/// A running server task that copies a project.
interface CopyTask {
	taskId: string;
	project: ProjectInfo;
}

interface ProjectListContext {
	navigate: NavigateFunction;
	projects: ProjectInfo[];
	deletable: ProjectInfo | null;
	setDeletable: (p: ProjectInfo) => void;
	onDelete: (b: boolean) => void;
	copyTask: CopyTask | null;
	onCopy: (p: ProjectInfo) => void;
}

function useProjectListContext(): ProjectListContext {
	const { t } = useTranslation();
	const navigate = useNavigate();
	const projects: ProjectInfo[] = useLoaderData();
	const [deletable, setDeletable] = React.useState<ProjectInfo | null>(null);
	const [copyTask, setCopyTask] = React.useState<CopyTask | null>(null);
	// a ref, so that a double click does not start two copies before the
	// component is rendered again
	const isCopying = React.useRef(false);

	const onCopy = async (p: ProjectInfo) => {
		if (isCopying.current) {
			return;
		}
		isCopying.current = true;
		const name = t("projects.copyName", { name: p.name });
		const res = await api.copyProject(p.id, name);
		isCopying.current = false;
		if (res.isErr) {
			errors.navigate(navigate, "loadErrors.copyProject", res);
			return;
		}
		setCopyTask({ taskId: res.value.id, project: p });
	};

	const onDelete = (b: boolean) => {
		if (!b || !deletable) {
			setDeletable(null);
			return;
		}
		const p = deletable;
		const idx = projects.indexOf(p);
		if (idx > -1) {
			projects.splice(idx, 1);
		}
		setDeletable(null);
		api.deleteProject(p.id).then(res => {
			if (res.isErr) {
				errors.navigate(navigate, "loadErrors.deleteProject", res);
			}
		});
	};

	return {
		navigate,
		projects,
		deletable,
		setDeletable,
		onDelete,
		copyTask,
		onCopy,
	};
}

/// The list of the projects of the user. Each navigation to the list has a
/// new location key, also when the list is already shown. With this key the
/// state of the list is reset: when a copy task is ready, it navigates to the
/// list again, which reloads the projects and replaces the task panel.
export const ProjectList = () => {
	const { key } = useLocation();
	return <ProjectListPage key={key} />;
};

const ProjectListPage = () => {
	const { t } = useTranslation();
	const ctx = useProjectListContext();
	if (ctx.copyTask) {
		return <CopyTaskPanel task={ctx.copyTask} />;
	}
	const content = !ctx.projects || ctx.projects.length === 0
		? <NoContentPanel ctx={ctx} />
		: <ProjectTable ctx={ctx} />;

	return (
		<div>
			<div className="container-fluid">
				<FluidBreadcrumbRow
					active={t("projects.title")}
					path={[["/", t("common.home")]]}
				/>
				<div className="row justify-content-center">
					<div className="col-12 col-md-10 col-lg-8">
						{content}
					</div>
				</div>
			</div>
			<DeleteDialog ctx={ctx} />
		</div>
	);
};

type Props = { ctx: ProjectListContext };

const CopyTaskPanel = ({ task }: { task: CopyTask }) => {
	const { t } = useTranslation();
	return (
		<div className="container-fluid">
			<FluidBreadcrumbRow
				active={task.project.name}
				path={[
					["/", t("common.home")],
					[LIST_URL, t("projects.title")],
				]}
			/>
			<div className="row justify-content-center">
				<div className="col-12 col-md-10 col-lg-8 mt-4">
					<TaskPanel
						taskId={task.taskId}
						message={t("projects.copyingMessage", {
							name: task.project.name,
						})}
						getTargetUrl={() => LIST_URL}
						// the list is already in the history
						replace
					/>
				</div>
			</div>
		</div>
	);
};

const NoContentPanel = ({ ctx }: Props) => {
	const { t } = useTranslation();
	return (
		<>
			<div className="text-center my-3">
				{t("projects.noProjects")}
				<div className="my-3">
					<Link to="/ui/projects/new" className="btn btn-outline-primary">
						{t("projects.createFirst")}
					</Link>
				</div>
			</div>
		</>
	);
};

const ProjectTable = ({ ctx }: Props) => {
	const { t } = useTranslation();
	const rows = ctx.projects.map(p => (
		<tr key={p.id}>
			<td>
				<Link to={`/ui/projects/${p.id}`} className="text-decoration-none">
					{p.name}
				</Link>
			</td>
			<td className="text-end">
				<div className="d-flex gap-2 justify-content-end">
					<EditIcon
						onClick={() => ctx.navigate(`/ui/projects/${p.id}`)}
						tooltip={t("projects.edit")} />
					<CopyIcon
						onClick={() => ctx.onCopy(p)}
						tooltip={t("projects.copy")} />
					<DeleteIcon
						color="#dc3545"
						onClick={() => ctx.setDeletable(p)}
						tooltip={t("projects.delete")} />
				</div>
			</td>
		</tr>
	));

	return (
		<div>
			<table className="table table-hover">
				<thead>
					<tr>
						<th>{t("projects.project")}</th>
						<th className="text-end">{t("common.actions")}</th>
					</tr>
				</thead>
				<tbody>
					{rows}
					<tr>
						<td></td>
						<td className="text-end">
							<AddIcon
								tooltip={t("projects.createNew")}
								onClick={() => ctx.navigate("/ui/projects/new")}
							/>
						</td>
					</tr>
				</tbody>
			</table>
		</div>
	);
};

const DeleteDialog = ({ ctx }: Props) => {
	const { t } = useTranslation();
	if (!ctx.deletable) {
		return <></>;
	}
	return (
		<div
			className="modal d-block"
			style={{ backgroundColor: "rgba(0,0,0,0.5)" }}>
			<div className="modal-dialog">
				<div className="modal-content">
					<div className="modal-header">
						<h5 className="modal-title">{t("projects.deleteTitle")}</h5>
					</div>
					<div className="modal-body">
						<p>
							<Trans
								i18nKey="projects.deleteConfirm"
								values={{ name: ctx.deletable.name }}
								components={{ 1: <strong /> }}
							/>
						</p>
					</div>
					<div className="modal-footer">
						<button
							type="button"
							className="btn btn-secondary"
							onClick={() => ctx.onDelete(false)}>
							{t("common.cancel")}
						</button>
						<button
							type="button"
							className="btn btn-danger"
							onClick={() => ctx.onDelete(true)}>
							{t("common.delete")}
						</button>
					</div>
				</div>
			</div>
		</div>
	);
};
