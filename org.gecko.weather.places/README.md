# Places

Finds places in Germany by name, so that nobody has to look up coordinates for a new site. The
directory is in the bundle: what people look for is asked nowhere outside.

`PlaceDirectory` is the service. `data/places.tsv.gz` has a line for each place, the most populous first:
name, region (municipality, district, state), latitude, longitude.

The search goes through the whole list in memory. Behind the same service it can become an index
(Fennec Search) once more is asked of it than names of one country.

## Where the places come from

[GeoNames](https://www.geonames.org/), licensed under
[CC BY 4.0](https://creativecommons.org/licenses/by/4.0/). Changed here: populated places of Germany
only, without abandoned and historical ones and farms; names of municipality, district and state put
together; duplicates left out. A page that shows places has to name GeoNames.

```bash
curl -O https://download.geonames.org/export/dump/DE.zip && unzip DE.zip DE.txt
curl -o names.zip https://download.geonames.org/export/dump/alternatenames/DE.zip && unzip -d names names.zip DE.txt
python3 tools/places.py DE.txt names/DE.txt data/places.tsv.gz
```
