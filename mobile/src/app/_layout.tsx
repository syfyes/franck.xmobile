import { Stack } from "expo-router";
import { ActivityIndicator, View } from "react-native";
import { AuthProvider, useAuth } from "@/lib/auth";

export default function RootLayout() {
    return (
        <AuthProvider>
            <Navigation />
        </AuthProvider>
    );
}

function Navigation() {
    const { session, pret } = useAuth();

    if (!pret) {
        return (
            <View style={{ flex: 1, justifyContent: "center" }}>
                <ActivityIndicator size="large" />
            </View>
        );
    }

    // Écrans protégés : inaccessibles sans être connecté (redirection automatique vers /login)
    return (
        // Barre du haut opaque : sur iOS récent elle est transparente par défaut et recouvre le contenu
        <Stack screenOptions={{ headerTransparent: false, headerStyle: { backgroundColor: "white" }, headerShadowVisible: true }}>
            <Stack.Protected guard={!!session}>
                <Stack.Screen name="index" options={{ title: "Stock 3D" }} />
                <Stack.Screen name="scanner" options={{ title: "Scanner une boîte" }} />
                <Stack.Screen name="reference/nouvelle" options={{ title: "Nouvelle référence" }} />
                <Stack.Screen name="reference/[id]" options={{ title: "Référence" }} />
            </Stack.Protected>
            <Stack.Protected guard={!session}>
                <Stack.Screen name="login" options={{ headerShown: false }} />
            </Stack.Protected>
        </Stack>
    );
}
