import { useState } from "react";
import { KeyboardAvoidingView, Platform, StyleSheet, Text, View } from "react-native";
import { Bouton, Champ, couleurs, MessageErreur } from "@/components/ui";
import { ApiError } from "@/lib/api";
import { useAuth } from "@/lib/auth";

export default function LoginScreen() {
    const { connexion } = useAuth();
    const [email, setEmail] = useState("");
    const [password, setPassword] = useState("");
    const [erreur, setErreur] = useState<string | null>(null);
    const [chargement, setChargement] = useState(false);

    async function onConnexion() {
        setErreur(null);
        setChargement(true);
        try {
            await connexion(email, password);
        } catch (e) {
            setErreur(e instanceof ApiError ? e.message : "Erreur inattendue");
        } finally {
            setChargement(false);
        }
    }

    return (
        <KeyboardAvoidingView behavior={Platform.OS === "ios" ? "padding" : undefined} style={styles.page}>
            <View style={styles.carte}>
                <Text style={styles.titre}>Stock 3D</Text>
                <Text style={styles.sousTitre}>Gestion des boîtes de pièces imprimées</Text>

                <Champ label="Email" value={email} onChangeText={setEmail}
                    autoCapitalize="none" keyboardType="email-address" autoComplete="email" />
                <Champ label="Mot de passe" value={password} onChangeText={setPassword}
                    secureTextEntry autoComplete="password" onSubmitEditing={onConnexion} />

                <MessageErreur message={erreur} />
                <Bouton titre="Se connecter" onPress={onConnexion} chargement={chargement}
                    desactive={!email || !password} />
            </View>
        </KeyboardAvoidingView>
    );
}

const styles = StyleSheet.create({
    page: { flex: 1, justifyContent: "center", padding: 24, backgroundColor: couleurs.fond },
    carte: { backgroundColor: "white", borderRadius: 16, padding: 24, maxWidth: 420, width: "100%", alignSelf: "center" },
    titre: { fontSize: 28, fontWeight: "bold", color: couleurs.texte },
    sousTitre: { color: couleurs.gris, marginBottom: 24 },
});
