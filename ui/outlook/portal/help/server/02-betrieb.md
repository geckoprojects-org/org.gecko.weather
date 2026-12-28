---
title: Wetterserver betreiben
audience: operator
---

# Wetterserver betreiben

## Was er braucht

| Abhängigkeit | Wofür |
|---|---|
| Internet, HTTPS zu `opendata.dwd.de` und `www.dwd.de` | Vorhersagen und Liste der Stationen |
| Service-Registry | dort meldet er seine Dienste an |
| Anmeldedienst des Portals | prüft, wer aufruft |
| Dauerhaftes Datenverzeichnis | Standorte und Vorhersagen; gehört in die Sicherung |

## Rollen

| Rolle | Wer | Darf |
|---|---|---|
| `weather-user` | Personen | eigene Standorte pflegen und deren Vorhersage sehen |
| `weather-reader` | nur Zugänge | die Daten der Standorte ihres Eigentümers abholen, etwa für ein anderes Portal |

## Wenn etwas nicht geht

| Beobachtung | Ursache |
|---|---|
| Die Seite meldet, der Wetterserver sei nicht erreichbar | Er läuft nicht, oder er konnte sich an der Registry nicht anmelden. Ohne Anmeldung an der Registry bietet er seine Dienste nicht an. |
| Beim Anlegen heißt es, die Liste der Stationen werde noch geladen | Kurz nach dem Start normal. Bleibt es dabei, erreicht der Server den DWD nicht. |
| Die Vorhersage ist alt | Der DWD liefert nichts Neues, oder der Server erreicht ihn nicht |

## Datenschutz

Standorte sind Wohnorte. Sie liegen im Datenverzeichnis des Servers, zusammen mit der Id ihres Eigentümers.
