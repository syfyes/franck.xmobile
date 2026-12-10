import * as SecureStore from "expo-secure-store";
import { Platform } from "react-native";
import { Session } from "./types";

// Le jeton est stocké dans le trousseau chiffré du téléphone (Keychain / Keystore).
// La version web (démo sur PC) utilise le localStorage du navigateur.
const CLE = "stock3d.session";

export async function lireSession(): Promise<Session | null> {
    const brut = Platform.OS === "web" ? localStorage.getItem(CLE) : await SecureStore.getItemAsync(CLE);
    if (!brut) return null;
    try {
        return JSON.parse(brut) as Session;
    } catch {
        return null;
    }
}

export async function enregistrerSession(session: Session | null) {
    if (Platform.OS === "web") {
        if (session) localStorage.setItem(CLE, JSON.stringify(session));
        else localStorage.removeItem(CLE);
        return;
    }
    if (session) await SecureStore.setItemAsync(CLE, JSON.stringify(session));
    else await SecureStore.deleteItemAsync(CLE);
}
