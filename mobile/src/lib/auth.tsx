import { createContext, ReactNode, useContext, useEffect, useState } from "react";
import { api, definirJeton, quandSessionExpiree } from "./api";
import { enregistrerSession, lireSession } from "./storage";
import { Session } from "./types";

type AuthContextType = {
    session: Session | null;
    pret: boolean;
    estAdmin: boolean;
    connexion: (email: string, password: string) => Promise<void>;
    deconnexion: () => Promise<void>;
};

const AuthContext = createContext<AuthContextType | null>(null);

export function AuthProvider({ children }: { children: ReactNode }) {
    const [session, setSession] = useState<Session | null>(null);
    const [pret, setPret] = useState(false);

    async function changerSession(nouvelle: Session | null) {
        definirJeton(nouvelle?.token ?? null);
        await enregistrerSession(nouvelle);
        setSession(nouvelle);
    }

    useEffect(() => {
        lireSession().then((s) => {
            definirJeton(s?.token ?? null);
            setSession(s);
            setPret(true);
        });
        quandSessionExpiree(() => changerSession(null));
    }, []);

    async function connexion(email: string, password: string) {
        const s = await api<Session>("/auth/login", { method: "POST", body: { email, password } });
        await changerSession(s);
    }

    async function deconnexion() {
        await changerSession(null);
    }

    return (
        <AuthContext.Provider
            value={{ session, pret, estAdmin: session?.role === "ADMIN", connexion, deconnexion }}>
            {children}
        </AuthContext.Provider>
    );
}

export function useAuth() {
    const ctx = useContext(AuthContext);
    if (!ctx) throw new Error("useAuth doit être utilisé dans <AuthProvider>");
    return ctx;
}
