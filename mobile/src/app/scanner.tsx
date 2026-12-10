import { BarcodeScanningResult, CameraView, useCameraPermissions } from "expo-camera";
import { useRouter } from "expo-router";
import { useState } from "react";
import { ActivityIndicator, StyleSheet, Text, View } from "react-native";
import { Bouton, couleurs, MessageErreur } from "@/components/ui";
import { api, ApiError } from "@/lib/api";
import { Reference } from "@/lib/types";

export default function ScannerScreen() {
    const router = useRouter();
    const [permission, demanderPermission] = useCameraPermissions();
    const [enCours, setEnCours] = useState(false);
    const [erreur, setErreur] = useState<string | null>(null);

    async function onScan({ data }: BarcodeScanningResult) {
        if (enCours) return;
        setEnCours(true);
        setErreur(null);
        try {
            const reference = await api<Reference>("/reference/qr/" + encodeURIComponent(data));
            router.replace(`/reference/${reference.id}`);
        } catch (e) {
            setErreur(e instanceof ApiError && e.status === 404
                ? "Ce QR code ne correspond à aucune boîte"
                : e instanceof ApiError ? e.message : "Erreur inattendue");
        }
    }

    if (!permission) {
        return <ActivityIndicator style={{ flex: 1 }} />;
    }

    if (!permission.granted) {
        return (
            <View style={styles.centre}>
                <Text style={styles.texte}>L&apos;accès à la caméra est nécessaire pour scanner les boîtes.</Text>
                <Bouton titre="Autoriser la caméra" onPress={demanderPermission} />
            </View>
        );
    }

    return (
        <View style={{ flex: 1 }}>
            <CameraView
                style={{ flex: 1 }}
                facing="back"
                barcodeScannerSettings={{ barcodeTypes: ["qr"] }}
                onBarcodeScanned={enCours ? undefined : onScan}
            />
            <View style={styles.bandeau}>
                {erreur ? (
                    <>
                        <MessageErreur message={erreur} />
                        <Bouton titre="Scanner à nouveau" onPress={() => { setErreur(null); setEnCours(false); }} />
                    </>
                ) : (
                    <Text style={styles.texte}>{enCours ? "Recherche de la boîte…" : "Visez le QR code collé sur la boîte"}</Text>
                )}
            </View>
        </View>
    );
}

const styles = StyleSheet.create({
    centre: { flex: 1, justifyContent: "center", padding: 24, gap: 16 },
    texte: { textAlign: "center", fontSize: 16, color: couleurs.texte },
    bandeau: { padding: 16, backgroundColor: "white" },
});
