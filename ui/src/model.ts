/** The user types in the order of their limits; admins have no limits. */
export const USER_TYPES = ["STARTER", "ADVANCED", "PROFESSIONAL", "ADMIN"] as const;

export type UserType = (typeof USER_TYPES)[number];

/** The limits of a user; without a value, there is no limit. */
export interface UserLimits {
	/** Connected, heated buildings in a network calculation. */
	buildings?: number | null;
	projects?: number | null;
	/** Size of the uploaded files in megabytes (unpacked for ZIP archives). */
	uploadMb?: number | null;
}

export interface User {
	id: number;
	name: string;
	fullName: string;
	type: UserType;
	limits?: UserLimits | null;
	/**
	 * The selected UI language; `null` means: not selected yet, then German is
	 * used when it is the browser language, otherwise English.
	 */
	language?: string | null;
}

export interface UserData {
	name: string;
	password?: string;
	fullName: string;
	type: UserType;
}

export function isAdmin(user?: User | null): boolean {
	return user?.type === "ADMIN";
}

export interface Credentials {
	user: string;
	password: string;
}

export interface ProjectInfo {
	id: number;
	name: string;
	description: string;
}

export interface ClimateRegion {
	id: number;
	number: number;
	name: string;
	stationName: string;
	stationId: string;
}

export interface Fuel {
	id: number;
	refId: string;
	name: string;
	unit: string;
	calorificValue: number;
}

export interface Project {
	id: number;
	name: string;
	description?: string;
	climateRegion?: ClimateRegion;
	map: GeoMap;
	solutionId?: number;
}

export interface GeoMap {
	features: GeoFeature[];
}

export interface GeoFeature {
	type: "Feature";
	geometry: GeoPolygon | GeoLine;
	properties: { [key: string]: any };
}

export interface GeoPolygon {
	type: "Polygon";
	coordinates: number[][][];
}

export interface GeoLine {
	type: "LineString";
	coordinates: number[][];
}

export function isBuilding(f: GeoFeature): boolean {
	return f.properties && f.properties["@type"] === "building";
}

export function isStreet(f: GeoFeature): boolean {
	return f.properties && f.properties["@type"] == "street";
}

export enum BuildingType {
	HIGH_RISE = "HIGH_RISE",
	MULTI_FAMILY_SMALL = "MULTI_FAMILY_SMALL",
	MULTI_FAMILY_MEDIUM = "MULTI_FAMILY_MEDIUM",
	MULTI_FAMILY_LARGE = "MULTI_FAMILY_LARGE",
	BUILDING_PART = "BUILDING_PART",
	SINGLE_FAMILY = "SINGLE_FAMILY",
	END_TERRACE = "END_TERRACE",
	MID_TERRACE = "MID_TERRACE",
	HOUSE_GROUP = "HOUSE_GROUP",
	MULTI_GENERATION = "MULTI_GENERATION",
	/** A building that is not covered by the prediction model. */
	OTHER = "OTHER",
}

/**
 * Returns `true` when the heat demand and the peak load of buildings of the
 * given type can be estimated with the prediction model.
 */
export function isEstimable(type: BuildingType): boolean {
	return type !== BuildingType.OTHER;
}

export function buildingTypeFromString(value: string): BuildingType {
	switch (value?.toUpperCase()) {
		case "HIGH_RISE":
			return BuildingType.HIGH_RISE;
		case "MULTI_FAMILY_SMALL":
			return BuildingType.MULTI_FAMILY_SMALL;
		case "MULTI_FAMILY_MEDIUM":
			return BuildingType.MULTI_FAMILY_MEDIUM;
		case "MULTI_FAMILY_LARGE":
			return BuildingType.MULTI_FAMILY_LARGE;
		case "BUILDING_PART":
			return BuildingType.BUILDING_PART;
		case "SINGLE_FAMILY":
			return BuildingType.SINGLE_FAMILY;
		case "END_TERRACE":
			return BuildingType.END_TERRACE;
		case "MID_TERRACE":
			return BuildingType.MID_TERRACE;
		case "HOUSE_GROUP":
			return BuildingType.HOUSE_GROUP;
		case "OTHER":
			return BuildingType.OTHER;
		default:
			return BuildingType.MULTI_GENERATION;
	}
}

export enum ConstructionAge {
	AGE_1900_1918 = "AGE_1900_1918",
	AGE_1919_1948 = "AGE_1919_1948",
	AGE_1949_1978 = "AGE_1949_1978",
	AGE_1979_1995 = "AGE_1979_1995",
	AGE_1996_2009 = "AGE_1996_2009",
	AGE_2010_2030 = "AGE_2010_2030",
}

export function constructionAgeFromString(value: string): ConstructionAge {
	switch (value?.toUpperCase()) {
		case "AGE_1900_1918":
			return ConstructionAge.AGE_1900_1918;
		case "AGE_1919_1948":
			return ConstructionAge.AGE_1919_1948;
		case "AGE_1949_1978":
			return ConstructionAge.AGE_1949_1978;
		case "AGE_1979_1995":
			return ConstructionAge.AGE_1979_1995;
		case "AGE_1996_2009":
			return ConstructionAge.AGE_1996_2009;
		case "AGE_2010_2030":
			return ConstructionAge.AGE_2010_2030;
		default:
			return ConstructionAge.AGE_1979_1995;
	}
}

export function constructionAgeToString(age: ConstructionAge): string {
	switch (age) {
		case ConstructionAge.AGE_1900_1918:
			return "1900-1918";
		case ConstructionAge.AGE_1919_1948:
			return "1919-1948";
		case ConstructionAge.AGE_1949_1978:
			return "1949-1978";
		case ConstructionAge.AGE_1979_1995:
			return "1979-1995";
		case ConstructionAge.AGE_1996_2009:
			return "1996-2009";
		case ConstructionAge.AGE_2010_2030:
			return "2010-2030";
		default:
			return "1979-1995";
	}
}
export enum RoofType {
	FLAT = "FLAT",
	PITCHED = "PITCHED",
}

export function roofTypeFromString(value: string): RoofType {
	switch (value?.toUpperCase()) {
		case "FLAT":
			return RoofType.FLAT;
		case "PITCHED":
		default:
			return RoofType.PITCHED;
	}
}

export interface TaskState {
	id: string;
	status: TaskStatus;
	/** The error code if the task failed; translate it with `errorText`. */
	errorCode?: string;
	/** Technical details of the error, if any. */
	error?: string;
	result?: any;
}

export interface Solution {
	id: number;
	name: string;
	projectId: number;
	calculatedAt: string;
	heatDemand: number;
	length: number;
}

export enum TaskStatus {
	RUNNING = "RUNNING",
	READY = "READY",
	ERROR = "ERROR",
}

export function round(num: number, places: number): number {
	const f = Math.pow(10, places);
	return Math.round(num * f) / f;
}
