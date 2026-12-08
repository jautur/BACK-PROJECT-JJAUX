-- L'estat de seguretat de l'autenticació deixa de viure en memòria: un reinici ja no esborra
-- els bloquejos de login ni els codis de recuperació de contrasenya pendents.

-- Intents fallits de login. La clau és l'identificador escrit (correu o usuari) en minúscules, existisca o no el compte.
CREATE TABLE intents_login (
    clau            VARCHAR(255) PRIMARY KEY,
    fallades        INTEGER      NOT NULL,
    primera_fallada TIMESTAMPTZ  NOT NULL,
    bloquejat_fins  TIMESTAMPTZ
);

CREATE INDEX intents_login_primera_fallada ON intents_login (primera_fallada);

-- Codi de recuperació pendent: un per usuari. Es guarda el resum SHA-256, mai el codi.
CREATE TABLE codis_recuperacio (
    usuari_id       UUID PRIMARY KEY REFERENCES usuaris(id) ON DELETE CASCADE,
    codi_hash       VARCHAR(64)  NOT NULL,
    caducitat       TIMESTAMPTZ  NOT NULL,
    intents_fallits INTEGER      NOT NULL DEFAULT 0
);

CREATE INDEX codis_recuperacio_caducitat ON codis_recuperacio (caducitat);
