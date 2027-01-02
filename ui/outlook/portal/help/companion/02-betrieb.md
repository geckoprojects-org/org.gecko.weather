---
title: Verbindung zum Wetterserver
audience: operator
---

# Verbindung zum Wetterserver

Der Companion holt Standorte und Vorhersagen von einem Wetterserver in einem anderen Portal und speichert sie. Den DWD fragt er nicht selbst.

## Was er braucht

| Angabe | Woher |
|---|---|
| Adresse der Registry und des Anmeldedienstes | vom Portal des Wetterservers |
| Client-Id und Geheimnis eines Zugangs | dort angelegt; der Zugang bestimmt, wessen Standorte erscheinen |
| CA des anderen Portals | nur, wenn es keine öffentliche verwendet |
| Dauerhaftes Datenverzeichnis | darin liegt der letzte Stand |

## Wer die Standorte sieht

Personen mit der Rolle `weather-companion-user`. Sie sehen alle Standorte des gemeinsamen Zugangs mit ihren Koordinaten.

Jede dieser Personen kann dazu einen eigenen Zugang eingeben. Dessen Standorte sieht nur sie. Möglich sind höchstens 20 solche Verbindungen, alle zum selben Wetterserver.

Die Geheimnisse dieser Zugänge liegen unverschlüsselt im Datenverzeichnis des Companion und damit auch in dessen Sicherungen. Bewahren Sie die Sicherungen entsprechend auf.

## Wenn keine Standorte erscheinen

Die Seite sagt, ob es an der Verbindung liegt oder am Wetterserver kein Standort angelegt ist.

1. Hat der Eigentümer des Zugangs am Wetterserver Standorte angelegt?
2. Gilt der Zugang noch? Wird er widerrufen oder passt das Geheimnis nicht, meldet die Seite „lehnt den gemeinsamen Zugang dieses Portals ab“, und im Protokoll steht `the access is refused`. Sieben Tage nach der ersten Ablehnung löscht der Companion, was er mit diesem Zugang geholt hat; Client-Id und Geheimnis bleiben eingetragen. Ist der Wetterserver nur nicht erreichbar, löscht er nichts.
3. Erreicht der Companion das andere Portal? Im Protokoll steht `[default]` vor allem, was die Verbindung betrifft.

Ein Standort, den es am Wetterserver nicht mehr gibt, verschwindet beim nächsten Abruf.

## Eigene Wetterstation

Eine WS90 lässt sich über einen Funkempfänger anschließen, der ihre Werte per MQTT an den Broker dieses Portals sendet. Der Companion braucht dafür die Adresse des Brokers, ein eigenes Zertifikat und die Koordinaten der Station.

Entfernen Sie die Koordinaten oder verschieben Sie die Station um mehr als 100 m, werden ihre bisherigen Messwerte gelöscht.

Auf der Wetterseite steht neben der Auswahl für die Station, wo es hakt. Erscheinen keine Messwerte, steht Genaueres im Protokoll hinter `[station]`:

| Meldung | Bedeutung |
|---|---|
| `no connection to …` | Broker nicht erreichbar oder Zertifikat nicht angenommen; der Companion versucht es weiter |
| `connected to …`, danach nichts | Der Empfänger sendet nicht, oder der Companion darf das Topic nicht lesen |
| `… offline` | Der Empfänger ist vom Broker getrennt |
| `test telegram from …` | Ein Testtelegramm des Empfängers ist angekommen; es wird nicht als Messwert gespeichert |
| `ignored: … sensor …` | Eine zweite Station ist zu hören, etwa die eines Nachbarn; die eigene über ihre Sensor-Id festlegen |
| `needs its latitude and longitude …` | Koordinaten fehlen oder sind keine Dezimalgrad |
