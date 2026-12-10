import { Alert, Platform } from "react-native";

/** Boîte de confirmation qui fonctionne aussi sur la version web. */
export function confirmer(titre: string, message: string): Promise<boolean> {
    if (Platform.OS === "web") {
        return Promise.resolve(window.confirm(`${titre}\n\n${message}`));
    }
    return new Promise((resolve) =>
        Alert.alert(titre, message, [
            { text: "Annuler", style: "cancel", onPress: () => resolve(false) },
            { text: "Confirmer", style: "destructive", onPress: () => resolve(true) },
        ]),
    );
}
