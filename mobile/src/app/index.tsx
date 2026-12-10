import { Stack, useFocusEffect, useRouter } from "expo-router";
import { useCallback, useEffect, useState } from "react";
import { FlatList, Pressable, RefreshControl, ScrollView, StyleSheet, Switch, Text, TextInput, View } from "react-native";
import { Bouton, couleurs, MessageErreur, Puce } from "@/components/ui";
import { api, ApiError } from "@/lib/api";
import { useAuth } from "@/lib/auth";
import { Client, Reference } from "@/lib/types";

export default function ListeScreen() {
    const router = useRouter();
    const { session, deconnexion } = useAuth();

    const [texte, setTexte] = useState("");
    const [client, setClient] = useState<string | null>(null);
    const [materiau, setMateriau] = useState<string | null>(null);
    const [enStock, setEnStock] = useState(false);

    const [references, setReferences] = useState<Reference[]>([]);
    const [clients, setClients] = useState<Client[]>([]);
    const [materiaux, setMateriaux] = useState<string[]>([]);
    const [chargement, setChargement] = useState(false);
    const [erreur, setErreur] = useState<string | null>(null);

    const charger = useCallback(async () => {
        setChargement(true);
        setErreur(null);
        const params = new URLSearchParams();
        if (texte.trim()) params.append("texte", texte.trim());
        if (client) params.append("client", client);
        if (materiau) params.append("materiau", materiau);
        if (enStock) params.append("enStock", "true");
        try {
            setReferences(await api<Reference[]>("/reference?" + params.toString()));
        } catch (e) {
            setErreur(e instanceof ApiError ? e.message : "Erreur inattendue");
        } finally {
            setChargement(false);
        }
    }, [texte, client, materiau, enStock]);

    // Recherche « au fil de la frappe », avec un petit délai pour ne pas surcharger le serveur
    useEffect(() => {
        const minuteur = setTimeout(charger, 300);
        return () => clearTimeout(minuteur);
    }, [charger]);

    // Rafraîchit la liste et les filtres en revenant sur l'écran (après une création / un mouvement)
    useFocusEffect(useCallback(() => {
        charger();
        api<Client[]>("/client").then(setClients).catch(() => {});
        api<string[]>("/reference/materiaux").then(setMateriaux).catch(() => {});
        // eslint-disable-next-line react-hooks/exhaustive-deps
    }, []));

    return (
        <View style={styles.page}>
            <Stack.Screen options={{
                headerRight: () => (
                    <Pressable onPress={deconnexion} style={{ paddingHorizontal: 8 }}>
                        <Text style={{ color: couleurs.primaire }}>Déconnexion</Text>
                    </Pressable>
                ),
            }} />

            <View style={styles.filtres}>
                <TextInput
                    style={styles.recherche}
                    placeholder="Rechercher : 789 v1.78, GROSCLIENT, ABS…"
                    placeholderTextColor={couleurs.gris}
                    value={texte}
                    onChangeText={setTexte}
                    autoCapitalize="none"
                    clearButtonMode="while-editing"
                />
                <ScrollView horizontal showsHorizontalScrollIndicator={false} style={styles.puces}>
                    {clients.map((c) => (
                        <Puce key={c.id} texte={c.nom} actif={client === c.nom}
                            onPress={() => setClient(client === c.nom ? null : c.nom)} />
                    ))}
                </ScrollView>
                <ScrollView horizontal showsHorizontalScrollIndicator={false} style={styles.puces}>
                    {materiaux.map((m) => (
                        <Puce key={m} texte={m} actif={materiau === m}
                            onPress={() => setMateriau(materiau === m ? null : m)} />
                    ))}
                </ScrollView>
                <View style={styles.ligneSwitch}>
                    <Text style={{ color: couleurs.texte }}>En stock uniquement</Text>
                    <Switch value={enStock} onValueChange={setEnStock} />
                </View>
            </View>

            <MessageErreur message={erreur} />

            <FlatList
                data={references}
                keyExtractor={(r) => String(r.id)}
                refreshControl={<RefreshControl refreshing={chargement} onRefresh={charger} />}
                ListHeaderComponent={
                    <Text style={styles.compteur}>
                        {references.length} référence(s) · connecté : {session?.email}
                    </Text>
                }
                ListEmptyComponent={!chargement ? <Text style={styles.vide}>Aucune référence trouvée</Text> : undefined}
                renderItem={({ item }) => (
                    <Pressable style={styles.carte} onPress={() => router.push(`/reference/${item.id}`)}>
                        <View style={{ flex: 1 }}>
                            <Text style={styles.titreCarte}>
                                {item.client.nom} · modèle {item.modele} v{item.version}
                            </Text>
                            <Text style={styles.detail}>
                                n°{item.numero} · {item.materiau} · {item.coucheMm}mm · {item.dateImpression}
                            </Text>
                            <Text style={styles.emplacement}>📦 {item.emplacement ?? "Emplacement non renseigné"}</Text>
                        </View>
                        <View style={[styles.badge, item.quantite === 0 && styles.badgeVide]}>
                            <Text style={styles.badgeTexte}>{item.quantite}</Text>
                        </View>
                    </Pressable>
                )}
            />

            <View style={styles.actions}>
                <Bouton titre="Scanner" variante="secondaire" onPress={() => router.push("/scanner")} style={{ flex: 1 }} />
                <Bouton titre="+ Nouvelle" onPress={() => router.push("/reference/nouvelle")} style={{ flex: 1 }} />
            </View>
        </View>
    );
}

const styles = StyleSheet.create({
    page: { flex: 1, backgroundColor: couleurs.fond },
    filtres: { padding: 12, paddingBottom: 4, backgroundColor: "white" },
    recherche: {
        borderWidth: 1, borderColor: couleurs.bordure, borderRadius: 10, paddingHorizontal: 12,
        paddingVertical: 10, fontSize: 16, color: couleurs.texte,
    },
    puces: { marginTop: 8, flexGrow: 0 },
    ligneSwitch: { flexDirection: "row", justifyContent: "space-between", alignItems: "center", marginTop: 6 },
    compteur: { color: couleurs.gris, paddingHorizontal: 12, paddingTop: 8 },
    vide: { textAlign: "center", color: couleurs.gris, marginTop: 40 },
    carte: {
        flexDirection: "row", alignItems: "center", backgroundColor: "white", marginHorizontal: 12,
        marginTop: 8, padding: 12, borderRadius: 10,
    },
    titreCarte: { fontSize: 16, fontWeight: "600", color: couleurs.texte },
    detail: { color: couleurs.gris, marginTop: 2 },
    emplacement: { color: couleurs.texte, marginTop: 4, fontSize: 13 },
    badge: {
        minWidth: 44, height: 44, borderRadius: 22, backgroundColor: couleurs.succes,
        alignItems: "center", justifyContent: "center", marginLeft: 8, paddingHorizontal: 6,
    },
    badgeVide: { backgroundColor: couleurs.gris },
    badgeTexte: { color: "white", fontWeight: "bold", fontSize: 18 },
    actions: { flexDirection: "row", gap: 12, padding: 12, backgroundColor: "white" },
});
