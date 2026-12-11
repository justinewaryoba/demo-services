#!/bin/bash

# This script installs the security-library JAR file into the local Maven repository.
./mvnw install:install-file \
  -Dfile=libs/bancassurance-security-library-0.0.4.jar \
  -DgroupId=com.nmb.bancassurance \
  -DartifactId=security-library \
  -Dversion=0.0.4 \
  -Dpackaging=jar

# This script installs the shared-service JAR file into the local Maven repository.
./mvnw  install:install-file \
  -Dfile=libs/bancassurance-shared-service-0.0.7.jar \
  -DgroupId=com.nmb.bancassurance \
  -DartifactId=shared \
  -Dversion=0.0.7 \
  -Dpackaging=jar
