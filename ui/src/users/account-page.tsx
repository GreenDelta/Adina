import React, { useState } from "react";
import { useOutletContext } from "react-router-dom";
import { useTranslation } from "react-i18next";
import * as api from "../api";
import { User } from "../model";
import { LANGUAGES, Language, currentLanguage, isLanguage } from "../i18n";
import { UserForm } from "./user-form";

/// The account page of the current user: the user data form and the
/// personal settings.
export const AccountPage = () => {
	return (
		<>
			<UserForm />
			<div className="row justify-content-center mt-4">
				<div className="col-12 col-md-8 col-lg-6">
					<LimitsTable />
				</div>
			</div>
			<div className="row justify-content-center mt-4">
				<div className="col-12 col-md-8 col-lg-6">
					<LanguageSettings />
				</div>
			</div>
		</>
	);
};

/// The user type and the limits of the current user.
const LimitsTable = () => {
	const { t } = useTranslation();
	const [user] = useOutletContext<[User]>();
	const limits = user.limits;
	const valueOf = (limit?: number | null, unit?: string) =>
		limit == null
			? t("limits.unlimited")
			: unit ? `${limit} ${unit}` : `${limit}`;

	return (
		<>
			<h5 className="border-bottom pb-2">{t("limits.title")}</h5>
			<table className="table table-sm table-borderless">
				<tbody>
					<tr>
						<td>{t("limits.userType")}</td>
						<td className="text-end">{t(`userTypes.${user.type}`)}</td>
					</tr>
					<tr>
						<td>{t("limits.buildings")}</td>
						<td className="text-end">{valueOf(limits?.buildings)}</td>
					</tr>
					<tr>
						<td>{t("limits.projects")}</td>
						<td className="text-end">{valueOf(limits?.projects)}</td>
					</tr>
					<tr>
						<td>{t("limits.upload")}</td>
						<td className="text-end">{valueOf(limits?.uploadMb, "MB")}</td>
					</tr>
				</tbody>
			</table>
		</>
	);
};

const LanguageSettings = () => {
	const { t } = useTranslation();
	const [user, setUser] = useOutletContext<[User, (u: User) => void]>();
	const [saving, setSaving] = useState(false);
	const [error, setError] = useState<string | null>(null);
	// without a selected language, the default language is active and shown
	const value = isLanguage(user.language) ? user.language : currentLanguage();

	const onChange = async (lang: string) => {
		if (!isLanguage(lang)) return;
		setSaving(true);
		setError(null);
		const res = await api.setLanguage(lang);
		setSaving(false);
		if (res.isErr) {
			setError(t("settings.saveFailed"));
		} else {
			// updates the user in the root component which then applies the
			// language; see `applyUserLanguage`
			setUser(res.value);
		}
	};

	return (
		<>
			<h5 className="border-bottom pb-2">{t("settings.title")}</h5>
			{error && (
				<div className="alert alert-danger" role="alert">
					{error}
				</div>
			)}
			<div className="mb-3">
				<label className="form-label" htmlFor="languageSelect">
					{t("settings.language")}
				</label>
				<select
					id="languageSelect"
					className="form-select"
					value={value}
					disabled={saving}
					onChange={e => onChange(e.target.value)}>
					{LANGUAGES.map(lang => (
						<option key={lang} value={lang}>
							{t(`languages.${lang}`)}
						</option>
					))}
				</select>
			</div>
		</>
	);
};
