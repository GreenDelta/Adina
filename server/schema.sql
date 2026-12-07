-- drop database if exists bioheating;
-- create database bioheating;

drop table if exists tbl_sequences cascade;
create table tbl_sequences (
  seq_name varchar(255) not null primary key,
  seq_value bigint not null
);
insert into tbl_sequences(seq_name, seq_value) values('entity_seq', 0);

drop table if exists tbl_users cascade;
create table tbl_users (
    id int not null primary key,
    username varchar not null unique,
    password varchar,
    full_name varchar,
    user_type varchar,
    language varchar
);

drop table if exists tbl_buildings cascade;
create table tbl_buildings (
    id int not null primary key,
    name varchar,
    city_id varchar,
    coordinates bytea,
    f_map int,
    roof_type varchar,
    function_code varchar,
    function_label varchar,
    building_type varchar,
    construction_age varchar,
    height double precision,
    ground_area double precision,
    country varchar,
    locality varchar,
    postal_code varchar,
    street varchar,
    street_number varchar,
    climate_zone int,
    heat_demand double precision,
    peak_load double precision,
    warm_water_fraction double precision,
    is_heated boolean,
    is_supply_center boolean,
    is_included boolean
);

drop table if exists tbl_streets cascade;
create table tbl_streets (
    id int not null primary key,
    name varchar,
    coordinates bytea,
    f_map int,
    is_excluded boolean,
    osm_id bigint
);

drop table if exists tbl_maps cascade;
create table tbl_maps (
    id int not null primary key,
    crs varchar
);

drop table if exists tbl_climate_regions cascade;
create table tbl_climate_regions (
    id int not null primary key,
    number int,
    name varchar,
    station_name varchar,
    station_id varchar
);

drop table if exists tbl_fuels cascade;
create table tbl_fuels (
    id int not null primary key,
    ref_id varchar,
    name varchar,
    unit varchar,
    calorific_value double precision
);

drop table if exists tbl_projects cascade;
create table tbl_projects (
    id int not null primary key,
    name varchar,
    description text,
    f_map int,
    f_user int,
    f_climate_region int
);

drop table if exists tbl_solutions cascade;
create table tbl_solutions (
    id int not null primary key,
    f_project int,
    image bytea,
    calculated_at bigint,
    heat_demand double precision,
    length double precision
);

drop table if exists tbl_solution_nodes cascade;
create table tbl_solution_nodes (
    id int not null primary key,
    f_solution int,
    f_building int,
    x double precision,
    y double precision
);

drop table if exists tbl_solution_edges cascade;
create table tbl_solution_edges (
    id int not null primary key,
    f_solution int,
    f_source_node int,
    f_target_node int,
    length double precision,
    coordinates bytea
);
