import Constants from "expo-constants";
import { Platform } from "react-native";

/**
 * Adresse du backend :
 *  1. variable EXPO_PUBLIC_API_URL (fichier .env) si définie ;
 *  2. sinon, même machine que le serveur Expo (pratique avec Expo Go sur le Wi-Fi), port 8080.
 */
function adresseParDefaut() {
    if (Platform.OS === "web") return "http://localhost:8080";
    const hote = Constants.expoConfig?.hostUri?.split(":")[0];
    return hote ? `http://${hote}:8080` : "http://localhost:8080";
}

export const API_URL = process.env.EXPO_PUBLIC_API_URL ?? adresseParDefaut();

export class ApiError extends Error {
    constructor(
        message: string,
        public status: number,
        public champs: Record<string, string> = {},
        public id?: number,
    ) {
        super(message);
    }
}

let jeton: string | null = null;
let surSessionExpiree: () => void = () => {};

export function definirJeton(nouveau: string | null) {
    jeton = nouveau;
}

export function quandSessionExpiree(callback: () => void) {
    surSessionExpiree = callback;
}

type Options = { method?: "GET" | "POST" | "PUT" | "DELETE"; body?: unknown };

export async function api<T>(chemin: string, options: Options = {}): Promise<T> {
    const headers: Record<string, string> = { Accept: "application/json" };
    if (options.body !== undefined) headers["Content-Type"] = "application/json";
    if (jeton) headers.Authorization = "Bearer " + jeton;

    let reponse: Response;
    try {
        reponse = await fetch(API_URL + chemin, {
            method: options.method ?? "GET",
            headers,
            body: options.body !== undefined ? JSON.stringify(options.body) : undefined,
        });
    } catch {
        throw new ApiError(`Serveur injoignable (${API_URL})`, 0);
    }

    if (reponse.status === 401 && jeton) {
        // Jeton expiré ou révoqué : retour à l'écran de connexion
        surSessionExpiree();
    }

    const texte = await reponse.text();
    const donnees = texte ? JSON.parse(texte) : null;

    if (!reponse.ok) {
        throw new ApiError(
            donnees?.message ?? `Erreur ${reponse.status}`,
            reponse.status,
            donnees?.champs ?? {},
            donnees?.id,
        );
    }
    return donnees as T;
}
