-- V1 — Fondations : extensions et utilitaires partagés du PMS.
-- Aucune table métier à ce stade (voir DB_MODEL.md, migrations V2+).

-- gen_random_uuid() est natif en PostgreSQL 13+ ; pgcrypto fournit des fonctions
-- cryptographiques utiles (dont digest) pour les empreintes de jetons d'invitation.
CREATE EXTENSION IF NOT EXISTS pgcrypto;
