import { useRouter } from "expo-router";
import { useState } from "react";
import { ScrollView, StyleSheet, Text, View } from "react-native";
import { Bouton, Champ, couleurs, MessageErreur } from "@/components/ui";
import { api, ApiError } from "@/lib/api";
import { NomReferenceAnalyse, Reference } from "@/lib/types";

type Formulaire = {
    client: string;
    numero: string;
    modele: string;
    version: string;
    coucheMm: string;
    materiau: string;
    dateImpression: string;
    quantite: string;
    emplacement: string;
};

const aujourdhui = () => new Date().toISOString().slice(0, 10);

export default function NouvelleReferenceScreen() {
    const router = useRouter();

    const [nomColle, setNomColle] = useState("");
    const [form, setForm] = useState<Formulaire>({
        client: "", numero: "", modele: "", version: "", coucheMm: "", materiau: "",
        dateImpression: aujourdhui(), quantite: "1", emplacement: "",
    });
    const [erreurs, setErreurs] = useState<Record<string, string>>({});
    const [erreur, setErreur] = useState<string | null>(null);
    const [idExistant, setIdExistant] = useState<number | null>(null);
    const [chargement, setChargement] = useState(false);

    const maj = (champ: keyof Formulaire) => (valeur: string) => setForm({ ...form, [champ]: valeur });

    /** Étape 1 (optionnelle) : on colle le nom écrit sur une boîte, le serveur le découpe en champs */
    async function onAnalyser() {
        setErreur(null);
        try {
            const r = await api<NomReferenceAnalyse>("/reference/analyse", { method: "POST", body: { nom: nomColle } });
            setForm({
                ...form,
                client: r.client, numero: r.numero, modele: r.modele, version: r.version,
                coucheMm: String(r.coucheMm), materiau: r.materiau, dateImpression: r.dateImpression,
            });
            setErreurs({});
        } catch (e) {
            setErreur(e instanceof ApiError ? e.message : "Erreur inattendue");
        }
    }

    async function onCreer() {
        setErreur(null);
        setErreurs({});
        setIdExistant(null);
        setChargement(true);
        try {
            const creee = await api<Reference>("/reference", {
                method: "POST",
                body: {
                    ...form,
                    coucheMm: form.coucheMm ? Number(form.coucheMm.replace(",", ".")) : null,
                    quantite: form.quantite ? Number(form.quantite) : 0,
                    emplacement: form.emplacement || null,
                },
            });
            router.replace(`/reference/${creee.id}`);
        } catch (e) {
            if (e instanceof ApiError) {
                setErreur(e.message);
                setErreurs(e.champs);
                if (e.status === 409 && e.id) setIdExistant(e.id);
            } else {
                setErreur("Erreur inattendue");
            }
        } finally {
            setChargement(false);
        }
    }

    const apercu = form.client && form.numero && form.modele && form.version && form.coucheMm && form.materiau
        ? `piece ${form.client.toUpperCase()} - ${form.numero} modèle ${form.modele} v${form.version} ${form.coucheMm}mm ${form.materiau.toUpperCase()} ${form.dateImpression}`
        : null;

    return (
        <ScrollView contentContainerStyle={styles.page} keyboardShouldPersistTaps="handled">
            <View style={styles.bloc}>
                <Text style={styles.titreBloc}>À partir d&apos;un nom existant</Text>
                <Champ label="Nom écrit sur la boîte" value={nomColle} onChangeText={setNomColle}
                    placeholder="piece GROSCLIENT - 12457 modèle 789 v1.2547 0.08mm ABS 2026-01-24"
                    autoCapitalize="none" multiline />
                <Bouton titre="Remplir automatiquement" variante="secondaire" onPress={onAnalyser} desactive={!nomColle.trim()} />
            </View>

            <View style={styles.bloc}>
                <Text style={styles.titreBloc}>Informations de la pièce</Text>
                <Champ label="Client" value={form.client} onChangeText={maj("client")} erreur={erreurs.client} autoCapitalize="characters" />
                <View style={styles.ligne}>
                    <View style={styles.col}><Champ label="N° pièce" value={form.numero} onChangeText={maj("numero")} erreur={erreurs.numero} keyboardType="number-pad" /></View>
                    <View style={styles.col}><Champ label="Modèle" value={form.modele} onChangeText={maj("modele")} erreur={erreurs.modele} /></View>
                </View>
                <View style={styles.ligne}>
                    <View style={styles.col}><Champ label="Version (sans « v »)" value={form.version} onChangeText={maj("version")} erreur={erreurs.version} keyboardType="decimal-pad" /></View>
                    <View style={styles.col}><Champ label="Couche (mm)" value={form.coucheMm} onChangeText={maj("coucheMm")} erreur={erreurs.coucheMm} keyboardType="decimal-pad" /></View>
                </View>
                <View style={styles.ligne}>
                    <View style={styles.col}><Champ label="Matériau" value={form.materiau} onChangeText={maj("materiau")} erreur={erreurs.materiau} autoCapitalize="characters" /></View>
                    <View style={styles.col}><Champ label="Date d'impression" value={form.dateImpression} onChangeText={maj("dateImpression")} erreur={erreurs.dateImpression} placeholder="AAAA-MM-JJ" /></View>
                </View>
            </View>

            <View style={styles.bloc}>
                <Text style={styles.titreBloc}>Rangement</Text>
                <View style={styles.ligne}>
                    <View style={styles.col}><Champ label="Quantité" value={form.quantite} onChangeText={maj("quantite")} erreur={erreurs.quantite} keyboardType="number-pad" /></View>
                    <View style={[styles.col, { flex: 2 }]}><Champ label="Emplacement" value={form.emplacement} onChangeText={maj("emplacement")} erreur={erreurs.emplacement} placeholder="Étagère A - niveau 2" /></View>
                </View>
            </View>

            {apercu && <Text style={styles.apercu}>Nom généré : {apercu}</Text>}

            <MessageErreur message={erreur} />
            {idExistant && (
                <Bouton titre="Ouvrir la boîte existante" variante="secondaire"
                    onPress={() => router.replace(`/reference/${idExistant}`)} style={{ marginBottom: 8 }} />
            )}
            <Bouton titre="Créer la référence" onPress={onCreer} chargement={chargement} />
        </ScrollView>
    );
}

const styles = StyleSheet.create({
    page: { padding: 12, backgroundColor: couleurs.fond, paddingBottom: 40 },
    bloc: { backgroundColor: "white", borderRadius: 10, padding: 12, marginBottom: 12 },
    titreBloc: { fontSize: 16, fontWeight: "600", marginBottom: 10, color: couleurs.texte },
    ligne: { flexDirection: "row", gap: 10 },
    col: { flex: 1 },
    apercu: { color: couleurs.gris, fontStyle: "italic", marginBottom: 8 },
});
