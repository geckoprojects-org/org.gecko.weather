---
title: Wetter
---

# Wetter

Diese Seite zeigt die Vorhersage für die Standorte, die dieses Portal von einem Wetterserver abholt. Oben stehen die nächsten 24 Stunden, darunter die nächsten sieben Tage. Gibt es mehrere Standorte, wählen Sie oben einen aus.

## Standorte ändern

Standorte werden am Portal des Wetterservers gepflegt, nicht hier. Eine Änderung dort erscheint hier meist in weniger als einer Minute, spätestens nach einigen Minuten.

Die gemeinsamen Standorte sehen alle, die hier das Wetter sehen dürfen.

## Eigene Standorte dazunehmen

Haben Sie am Portal des Wetterservers selbst Standorte, können Sie sie hier zusätzlich anzeigen. Nur Sie sehen sie.

1. Am Portal des Wetterservers einen Zugang anlegen. Es zeigt Client-Id und Geheimnis einmal an.
2. Hier **Eigene Verbindung** öffnen, beides eingeben und **Verbinden** wählen.

Nach wenigen Sekunden steht dort „verbunden“, und die Standorte erscheinen in der Vorhersage. Liegt einer davon am selben Ort wie ein gemeinsamer, sehen Sie ihn nur einmal, unter Ihrem Namen.

- Jeder Zugang lässt sich hier nur einmal verwenden.
- Das Geheimnis wird gespeichert und nicht wieder angezeigt. Sie können den Zugang nur ersetzen oder löschen.
- **Verbindung löschen** entfernt auch Ihre hier gespeicherten Vorhersagen. Den Zugang selbst widerrufen Sie am Portal des Wetterservers.

### Wenn der Zugang abgelehnt wird

Wird der Zugang am Wetterserver beendet oder sein Geheimnis erneuert, steht das unter **Eigene Verbindung** und in der Vorhersage bei Ihren Standorten, mit dem Zeitpunkt des letzten erfolgreichen Abrufs. Die zuletzt geholten Vorhersagen bleiben noch sieben Tage sichtbar, dann werden sie mit ihren Standorten hier gelöscht. Wann, steht im Hinweis. Gilt der Zugang vorher wieder, bleibt alles erhalten, danach wird es neu geholt. Mit **Zugang ersetzen** geben Sie den neuen Zugang oder das neue Geheimnis ein.

## Die eigene Wetterstation

Ist an dieses Portal eine Wetterstation angeschlossen, stehen ihre Messwerte unter **Jetzt**, die Vorhersage zum Vergleich darunter. Im Diagramm liegen ihre Linien über denen der Vorhersage. Die Messwerte sehen alle, die hier das Wetter sehen dürfen.

### Ob die Station sendet

Oben, neben der Auswahl für die Station, steht, ob Messwerte ankommen, und wann die letzten kamen:

| Anzeige | Bedeutung |
|---|---|
| **aktiv** | Der letzte Messwert ist höchstens zehn Minuten alt. |
| **Empfänger sendet Testwerte** | Der Funkempfänger schickt erfundene Werte zur Probe. Sie erscheinen nicht im Wetter. |
| **Empfänger verbunden, keine Werte der Station** | Der Funkempfänger ist da, hört aber die Wetterstation nicht. Prüfen Sie deren Batterie und den Abstand. |
| **Empfänger abgemeldet** | Der Funkempfänger hat keinen Strom oder kein Netz, oder er war noch nie angemeldet. |
| **keine Verbindung zum Broker** | Dieses Portal erreicht seinen eigenen Nachrichtendienst nicht. Wie es der Station geht, ist dann nicht bekannt. |

Die Anzeige wird einmal in der Minute erneuert.

### Die Station einem Standort zuordnen

Oben, neben der Auswahl des Standorts, legen Sie fest, wo die Messwerte erscheinen:

- **automatisch**: beim nächsten Standort, der höchstens 1 km von der Station entfernt ist. Gibt es dort keinen, erscheint die Station als eigener Standort.
- **ein Standort Ihrer Wahl**, egal wie weit er entfernt ist. Die Entfernung steht unten bei den Quellen.
- **keinem Standort**: Die Station steht als eigener Standort in der Liste.

Ihre Wahl gilt nur für Sie. Andere sehen die Station dort, wo sie es selbst festgelegt haben.

### Linien ausblenden

Über dem Diagramm steht für jede Station ein Kästchen, zum Beispiel **Löbichau (DWD Gera)** und die eigene Wetterstation, darunter je eines für Temperatur, Strahlung und Niederschlag. Ohne Haken verschwindet sie aus dem Bild. Der Browser merkt sich das.

Weitere Stationen des DWD zum Vergleich nehmen Sie am Portal des Wetterservers zu einem Standort dazu, höchstens zwei.

### Blasse Linien

Liefert eine Station nichts Neues, wird ihre Linie blass. Seit wann, steht neben dem Kästchen und unten bei **Quellen**. Eine Station, die noch nie Daten geliefert hat, steht dort ohne Linie. Bei der eigenen Wetterstation geschieht das nach zehn Minuten, bei einer Vorhersage nach neun Stunden.

### Wenn die Vorhersage fehlt

Gibt es für den Standort keine Vorhersage, zeigt das Diagramm die Messwerte der letzten Stunden allein.

Kommen seit mehr als zehn Minuten keine Messwerte, steht unter **Jetzt** nur noch die Vorhersage, mit dem Hinweis, wann die letzten Werte kamen.

## Wenn die Vorhersage alt ist

Die Seite zeigt immer den zuletzt geholten Stand, auch wenn der Wetterserver gerade nicht erreichbar ist. Dann steht oben, ob er nicht erreichbar ist oder den Zugang ablehnt, und wann der letzte Abruf gelang. Wann die Vorhersage vom DWD geholt wurde, steht neben **Neu lesen**. Kommt lange keine neue, sagt die Seite das in Rot.
