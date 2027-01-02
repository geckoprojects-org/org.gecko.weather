#!/usr/bin/env python3
# Copyright (c) 2012 - 2026 Data In Motion and others.
#
# This program and the accompanying materials are made
# available under the terms of the Eclipse Public License 2.0
# which is available at https://www.eclipse.org/legal/epl-2.0/
#
# SPDX-License-Identifier: EPL-2.0
"""Makes data/places.tsv.gz out of GeoNames' lists for Germany, see README.md.

usage: places.py DE.txt alternatenames/DE.txt places.tsv.gz
"""
import gzip
import sys

STATES = {
    '01': 'Baden-Württemberg', '02': 'Bayern', '03': 'Bremen', '04': 'Hamburg', '05': 'Hessen', '06': 'Niedersachsen',
    '07': 'Nordrhein-Westfalen', '08': 'Rheinland-Pfalz', '09': 'Saarland', '10': 'Schleswig-Holstein', '11': 'Brandenburg',
    '12': 'Mecklenburg-Vorpommern', '13': 'Sachsen', '14': 'Sachsen-Anhalt', '15': 'Thüringen', '16': 'Berlin'}
# historical, destroyed, abandoned, farms: nobody looks for the weather there
LEFT_OUT = {'PPLH', 'PPLCH', 'PPLW', 'PPLQ', 'PPLF'}


def german(alternate_names):
    """The preferred German name by id; the list itself has Munich and Cologne."""
    names = {}
    with open(alternate_names, encoding='utf-8') as f:
        for line in f:
            _, place, language, name, preferred, short, colloquial, historic = line.rstrip('\n').split('\t')[:8]
            if language == 'de' and not (short or colloquial or historic) and (preferred or place not in names):
                names[place] = name
    return names


def main(source, alternate_names, target):
    names = german(alternate_names)
    with open(source, encoding='utf-8') as f:
        rows = [line.rstrip('\n').split('\t') for line in f]
    district = {r[12]: r[1] for r in rows if r[7] == 'ADM3'}
    municipality = {r[13]: r[1].split(',')[0] for r in rows if r[7] == 'ADM4'}
    places = {}
    for r in rows:
        if r[6] != 'P' or r[7] in LEFT_OUT or r[10] not in STATES:
            continue
        # only where it is a city the world has a name for; the others are right, and their variants often are not
        name = (names.get(r[0], r[1]) if int(r[14] or 0) > 100_000 else r[1]).split(',')[0].strip()
        region = []
        for part in (municipality.get(r[13]), district.get(r[12], '').split(',')[0].removeprefix('Kreisfreie Stadt '), STATES[r[10]]):
            if part and part != name and part not in region:
                region.append(part)
        key = (name, ', '.join(region))
        population = int(r[14] or 0)
        # a place and its centre are in there as two
        if key not in places or places[key][2] < population:
            places[key] = (round(float(r[4]), 4), round(float(r[5]), 4), population)
    with open(target, 'wb') as raw, gzip.GzipFile(filename='', fileobj=raw, mode='wb', mtime=0) as out:
        for (name, region), (latitude, longitude, population) in sorted(places.items(), key=lambda e: (-e[1][2], e[0])):
            out.write(f'{name}\t{region}\t{latitude}\t{longitude}\n'.encode())
    print(len(places), 'places')


main(*sys.argv[1:])
