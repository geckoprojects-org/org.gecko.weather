[![CI Build](https://github.com/geckoprojects-org/org.gecko.weather/actions/workflows/build.yml/badge.svg)](https://github.com/geckoprojects-org/org.gecko.weather/actions/workflows/build.yml)[![License](https://github.com/geckoprojects-org/org.gecko.weather/actions/workflows/license.yml/badge.svg)](https://github.com/geckoprojects-org/org.gecko.weather/actions/workflows/license.yml )

# Gecko Weather

This project implements a basic Deutscher Wetter Dienst API that includes

* Weather API
* Weather Model
* Stations
* Weather Forecast
* Astrotime Time4J

The Weather API documentation is located in the [org.gecko.weather.api](org.gecko.weather.api/README.MD). The weather model is located in the *prg.gecko.weather.model* project.

The station service documentation is located in the [org.gecko.weather.dwd.stations](org.gecko.weather.dwd.stations/README.MD).

The forecast service documentation is located in the [org.gecko.weather.dwd.forecast](org.gecko.weather.dwd.forecast/README.MD).

The Time4J Astrotime Documentation is located in the [org.gecko.time4j](org.gecko.time4j/README.MD).



## Rest API

With the default configuration two rest resources deployed, ```station``` and ```forecast```.  

### station 

load a list of stations from the DWD and makes it searchable.

http://localhost:8081/weather/rest/station/name?name=jena

http://localhost:8081/weather/rest/station/location?latitude=51.01&longitude=11.56&radius=50000&max=10

### forecast

provides methods to start the fetching of weather reports for specific stations

http://localhost:8081/weather/rest/forecast/start/10554/

and methods to search and get weather forecast reports

http://localhost:8081/weather/rest/forecast/10554?startDate=Thu,%2010%20Oct%202024%2011:05:30%20CET



## Links

* [Documentation](https://github.com/geckoprojects-org/org.gecko.weather)
* [Source Code](https://github.com/geckoprojects-org/org.gecko.weather) (clone with `scm:git:git@github.com:geckoprojects-org/org.gecko.weather.git`)


## Developers

* **Juergen Albert** (jalbert) / [j.albert@datainmotion.com](mailto:j.albert@datainmotion.com) @ [Data In Motion](https://www.datainmotion.de) - *architect*, *developer*
* **Mark Hoffmann** (mhoffmann) / [m.hoffmann@datainmotion.com](mailto:m.hoffmann@datainmotion.com) @ [Data In Motion](https://www.datainmotion.de) - *developer*, *architect*

## Licenses

**Eclipse Public License 2.0**

## Copyright

Data In Motion Consuling GmbH - All rights reserved

-+
Data In Motion Consuling GmbH - [info@datainmotion.com](mailto:info@datainmotion.com)
