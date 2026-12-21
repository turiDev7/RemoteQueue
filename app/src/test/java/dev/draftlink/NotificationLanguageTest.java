package dev.draftlink;

import java.lang.reflect.Field;
import org.junit.Test;
import static org.junit.Assert.assertEquals;

public class NotificationLanguageTest {
    @Test public void notificationLabelsFollowSelectedLanguage() throws Exception {
        Field language=Language.class.getDeclaredField("english");
        language.setAccessible(true);
        boolean previous=language.getBoolean(null);
        try {
            language.setBoolean(null,true);
            assertEquals("Match found!",Language.t("¡Partida encontrada!"));
            assertEquals("Match accepted",Language.t("Partida aceptada"));
            assertEquals("Waiting for players…",Language.t("Esperando a los jugadores…"));
            assertEquals("Accept or decline here",Language.t("Acepta o rechaza desde aquí"));
            assertEquals("Accept",Language.t("Aceptar"));
            assertEquals("Decline",Language.t("Rechazar"));
            assertEquals("Champ Select",Language.t("Selección de campeón"));
            assertEquals("Background alerts",Language.t("Avisos en segundo plano"));
            assertEquals("Stop alerts",Language.t("Detener avisos"));
            assertEquals("Battery settings",Language.t("Ajustes de batería"));
            language.setBoolean(null,false);
            assertEquals("¡Partida encontrada!",Language.t("¡Partida encontrada!"));
            assertEquals("Aceptar",Language.t("Aceptar"));
            assertEquals("Rechazar",Language.t("Rechazar"));
            assertEquals("Avisos en segundo plano",Language.t("Avisos en segundo plano"));
        } finally {
            language.setBoolean(null,previous);
        }
    }
}
