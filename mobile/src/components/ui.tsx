import { ActivityIndicator, Pressable, StyleSheet, Text, TextInput, TextInputProps, View } from "react-native";

export const couleurs = {
    primaire: "#208AEF",
    texte: "#1b1f24",
    gris: "#6b7280",
    bordure: "#d1d5db",
    fond: "#f3f4f6",
    carte: "#ffffff",
    danger: "#dc2626",
    succes: "#16a34a",
};

type BoutonProps = {
    titre: string;
    onPress: () => void;
    variante?: "primaire" | "secondaire" | "danger" | "succes";
    chargement?: boolean;
    desactive?: boolean;
    style?: object;
};

export function Bouton({ titre, onPress, variante = "primaire", chargement, desactive, style }: BoutonProps) {
    const fond =
        variante === "secondaire" ? couleurs.carte
            : variante === "danger" ? couleurs.danger
                : variante === "succes" ? couleurs.succes
                    : couleurs.primaire;
    const couleurTexte = variante === "secondaire" ? couleurs.primaire : "white";
    return (
        <Pressable
            accessibilityRole="button"
            onPress={onPress}
            disabled={desactive || chargement}
            style={({ pressed }) => [
                styles.bouton,
                { backgroundColor: fond, opacity: desactive ? 0.4 : pressed ? 0.7 : 1 },
                variante === "secondaire" && { borderWidth: 1, borderColor: couleurs.primaire },
                style,
            ]}>
            {chargement ? <ActivityIndicator color={couleurTexte} /> : <Text style={[styles.boutonTexte, { color: couleurTexte }]}>{titre}</Text>}
        </Pressable>
    );
}

type ChampProps = TextInputProps & { label: string; erreur?: string };

export function Champ({ label, erreur, style, ...props }: ChampProps) {
    return (
        <View style={styles.champ}>
            <Text style={styles.label}>{label}</Text>
            <TextInput
                placeholderTextColor={couleurs.gris}
                style={[styles.input, erreur ? { borderColor: couleurs.danger } : null, style]}
                {...props}
            />
            {erreur ? <Text style={styles.erreurChamp}>{erreur}</Text> : null}
        </View>
    );
}

export function MessageErreur({ message }: { message: string | null }) {
    if (!message) return null;
    return <Text style={styles.erreur}>{message}</Text>;
}

export function Puce({ texte, actif, onPress }: { texte: string; actif: boolean; onPress: () => void }) {
    return (
        <Pressable onPress={onPress} style={[styles.puce, actif && styles.puceActive]}>
            <Text style={{ color: actif ? "white" : couleurs.texte }}>{texte}</Text>
        </Pressable>
    );
}

const styles = StyleSheet.create({
    bouton: { paddingVertical: 12, paddingHorizontal: 16, borderRadius: 10, alignItems: "center", justifyContent: "center" },
    boutonTexte: { fontSize: 16, fontWeight: "600" },
    champ: { marginBottom: 12 },
    label: { fontSize: 13, color: couleurs.gris, marginBottom: 4 },
    input: {
        borderWidth: 1, borderColor: couleurs.bordure, borderRadius: 8, backgroundColor: "white",
        paddingHorizontal: 12, paddingVertical: 10, fontSize: 16, color: couleurs.texte,
    },
    erreurChamp: { color: couleurs.danger, fontSize: 12, marginTop: 2 },
    erreur: { color: couleurs.danger, backgroundColor: "#fee2e2", padding: 10, borderRadius: 8, marginVertical: 8 },
    puce: {
        paddingHorizontal: 12, paddingVertical: 6, borderRadius: 16, borderWidth: 1,
        borderColor: couleurs.bordure, backgroundColor: "white", marginRight: 8,
    },
    puceActive: { backgroundColor: couleurs.primaire, borderColor: couleurs.primaire },
});
