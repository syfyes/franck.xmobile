export type Role = "ADMIN" | "OPERATEUR";

export type Session = { token: string; email: string; role: Role };

export type Client = { id: number; nom: string };

export type Reference = {
    id: number;
    nomComplet: string;
    client: Client;
    numero: string;
    modele: string;
    version: string;
    coucheMm: number;
    materiau: string;
    dateImpression: string;
    quantite: number;
    emplacement: string | null;
    codeQr: string;
    dateCreation: string;
    dateDernierMouvement: string | null;
};

export type TypeMouvement = "ENTREE" | "SORTIE";

export type Mouvement = {
    id: number;
    type: TypeMouvement;
    quantite: number;
    quantiteApres: number;
    date: string;
    auteur: { email: string };
    commentaire: string | null;
};

export type NomReferenceAnalyse = {
    client: string;
    numero: string;
    modele: string;
    version: string;
    coucheMm: number;
    materiau: string;
    dateImpression: string;
};
