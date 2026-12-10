import { useLocalSearchParams, useRouter } from "expo-router";
import { useEffect, useState } from "react";
import { ActivityIndicator, ScrollView, StyleSheet, Text, View } from "react-native";
import QRCode from "react-native-qrcode-svg";
import { Bouton, Champ, couleurs, MessageErreur } from "@/components/ui";
import { api, ApiError } from "@/lib/api";
import { useAuth } from "@/lib/auth";
import { confirmer } from "@/lib/confirmer";
import { Mouvement, Reference, TypeMouvement } from "@/lib/types";

export default function DetailsReferenceScreen() {
    const { id } = useLocalSearchParams<{ id: string }>();
    const router = useRouter();
    const { estAdmin } = useAuth();

    const [reference, setReference] = useState<Reference | null>(null);
    const [historique, setHistorique] = useState<Mouvement[]>([]);
    const [erreur, setErreur] = useState<string | null>(null);
    const [chargement, setChargement] = useState(true);
    const [enCours, setEnCours] = useState(false);

    const [quantite, setQuantite] = useState("1");
    const [commentaire, setCommentaire] = useState("");
    const [emplacement, setEmplacement] = useState<string | null>(null); // null = pas en édition

    useEffect(() => {
        let actif = true;
        Promise.all([
            api<Reference>(`/reference/${id}`),
            api<Mouvement[]>(`/reference/${id}/mouvement`),
        ])
            .then(([r, h]) => {
                if (!actif) return;
                setReference(r);
                setHistorique(h);
            })
            .catch((e) => actif && setErreur(e instanceof ApiError ? e.message : "Erreur inattendue"))
            .finally(() => actif && setChargement(false));
        return () => {
            actif = false;
        };
    }, [id]);

    async function mouvement(type: TypeMouvement, nombre: number) {
        setErreur(null);
        setEnCours(true);
        try {
            const r = await api<Reference>(`/reference/${id}/mouvement`, {
                method: "POST",
                body: { type, quantite: nombre, commentaire: commentaire || null },
            });
            setReference(r);
            setCommentaire("");
            setHistorique(await api<Mouvement[]>(`/reference/${id}/mouvement`));
        } catch (e) {
            setErreur(e instanceof ApiError ? e.message : "Erreur inattendue");
        } finally {
            setEnCours(false);
        }
    }

    async function enregistrerEmplacement() {
        setErreur(null);
        try {
            setReference(await api<Reference>(`/reference/${id}/emplacement`, { method: "PUT", body: { emplacement } }));
            setEmplacement(null);
        } catch (e) {
            setErreur(e instanceof ApiError ? e.message : "Erreur inattendue");
        }
    }

    async function supprimer() {
        if (!reference) return;
        const ok = await confirmer("Supprimer la référence ?",
            `${reference.nomComplet}\n\nL'historique des mouvements sera aussi supprimé.`);
        if (!ok) return;
        try {
            await api(`/reference/${id}`, { method: "DELETE" });
            router.back();
        } catch (e) {
            setErreur(e instanceof ApiError ? e.message : "Erreur inattendue");
        }
    }

    if (chargement) return <ActivityIndicator size="large" style={{ flex: 1 }} />;
    if (!reference) return <View style={styles.page}><MessageErreur message={erreur ?? "Référence introuvable"} /></View>;

    const nombre = parseInt(quantite, 10);
    const nombreValide = Number.isInteger(nombre) && nombre > 0;

    return (
        <ScrollView contentContainerStyle={styles.page} keyboardShouldPersistTaps="handled">
            <View style={styles.bloc}>
                <Text style={styles.nom} selectable>{reference.nomComplet}</Text>
                <Info label="Client" valeur={reference.client.nom} />
                <Info label="N° pièce" valeur={reference.numero} />
                <Info label="Modèle / version" valeur={`${reference.modele}  v${reference.version}`} />
                <Info label="Matériau / couche" valeur={`${reference.materiau}  ${reference.coucheMm} mm`} />
                <Info label="Imprimé le" valeur={reference.dateImpression} />
            </View>

            <View style={styles.bloc}>
                <Text style={styles.titreBloc}>Stock</Text>
                <Text style={[styles.stock, reference.quantite === 0 && { color: couleurs.gris }]}>
                    {reference.quantite} pièce(s)
                </Text>
                <View style={styles.ligne}>
                    <Bouton titre="− Retirer" variante="danger" style={styles.col} chargement={enCours}
                        desactive={!nombreValide} onPress={() => mouvement("SORTIE", nombre)} />
                    <View style={{ width: 70 }}>
                        <Champ label="Qté" value={quantite} onChangeText={setQuantite} keyboardType="number-pad"
                            style={{ textAlign: "center" }} />
                    </View>
                    <Bouton titre="+ Ajouter" variante="succes" style={styles.col} chargement={enCours}
                        desactive={!nombreValide} onPress={() => mouvement("ENTREE", nombre)} />
                </View>
                <Champ label="Commentaire (optionnel)" value={commentaire} onChangeText={setCommentaire}
                    placeholder="Livraison, rebut, réimpression…" />
                <MessageErreur message={erreur} />
            </View>

            <View style={styles.bloc}>
                <Text style={styles.titreBloc}>Emplacement</Text>
                {emplacement === null ? (
                    <View style={styles.ligne}>
                        <Text style={[styles.col, styles.valeur]}>{reference.emplacement ?? "Non renseigné"}</Text>
                        <Bouton titre="Déplacer" variante="secondaire" onPress={() => setEmplacement(reference.emplacement ?? "")} />
                    </View>
                ) : (
                    <>
                        <Champ label="Nouvel emplacement" value={emplacement} onChangeText={setEmplacement} autoFocus />
                        <View style={styles.ligne}>
                            <Bouton titre="Annuler" variante="secondaire" style={styles.col} onPress={() => setEmplacement(null)} />
                            <Bouton titre="Enregistrer" style={styles.col} onPress={enregistrerEmplacement} />
                        </View>
                    </>
                )}
            </View>

            <View style={[styles.bloc, { alignItems: "center" }]}>
                <Text style={styles.titreBloc}>QR code à coller sur la boîte</Text>
                <QRCode value={reference.codeQr} size={170} />
            </View>

            <View style={styles.bloc}>
                <Text style={styles.titreBloc}>Historique</Text>
                {historique.length === 0 && <Text style={styles.vide}>Aucun mouvement</Text>}
                {historique.map((m) => (
                    <View key={m.id} style={styles.mouvement}>
                        <Text style={{ color: m.type === "ENTREE" ? couleurs.succes : couleurs.danger, fontWeight: "600" }}>
                            {m.type === "ENTREE" ? "+" : "−"}{m.quantite} → {m.quantiteApres}
                        </Text>
                        <Text style={styles.detailMouvement}>
                            {new Date(m.date).toLocaleString("fr-FR")} · {m.auteur.email}
                            {m.commentaire ? `\n${m.commentaire}` : ""}
                        </Text>
                    </View>
                ))}
            </View>

            {estAdmin && <Bouton titre="Supprimer la référence" variante="danger" onPress={supprimer} />}
        </ScrollView>
    );
}

function Info({ label, valeur }: { label: string; valeur: string }) {
    return (
        <View style={styles.info}>
            <Text style={styles.labelInfo}>{label}</Text>
            <Text style={styles.valeur}>{valeur}</Text>
        </View>
    );
}

const styles = StyleSheet.create({
    page: { padding: 12, backgroundColor: couleurs.fond, paddingBottom: 40 },
    bloc: { backgroundColor: "white", borderRadius: 10, padding: 12, marginBottom: 12 },
    titreBloc: { fontSize: 16, fontWeight: "600", marginBottom: 10, color: couleurs.texte },
    nom: { fontSize: 15, fontWeight: "600", marginBottom: 10, color: couleurs.texte },
    info: { flexDirection: "row", justifyContent: "space-between", paddingVertical: 3 },
    labelInfo: { color: couleurs.gris },
    valeur: { color: couleurs.texte, fontSize: 15 },
    stock: { fontSize: 32, fontWeight: "bold", textAlign: "center", marginBottom: 12, color: couleurs.texte },
    ligne: { flexDirection: "row", gap: 10, alignItems: "center" },
    col: { flex: 1 },
    vide: { color: couleurs.gris, fontStyle: "italic" },
    mouvement: { borderTopWidth: 1, borderTopColor: couleurs.fond, paddingVertical: 8 },
    detailMouvement: { color: couleurs.gris, fontSize: 13 },
});
