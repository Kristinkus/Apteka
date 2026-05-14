--liquibase formatted sql

--changeset cursor:017-drop-favorite-pharmacies
DROP TABLE IF EXISTS favorite_pharmacies;
