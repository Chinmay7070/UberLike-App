package com.rideshare.location_service.Service;

import com.rideshare.location_service.Dto.DriverLocationRequest;
import com.rideshare.location_service.Dto.NearByDriverResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.Nullable;
import org.springframework.data.geo.*;
import org.springframework.data.redis.connection.RedisGeoCommands;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.domain.geo.GeoLocation;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
@Slf4j
@RequiredArgsConstructor
public class LocationService {

    private final RedisTemplate<String,String> redisTemplate;

    private static final String DRIVERS_GEO_KEY = "drivers:location";


    public void updateDrivers(DriverLocationRequest driverLocationRequest) {

        log.info("Updating location for driver : {}", driverLocationRequest.getDriverId());
        Point driverPoint = new Point(driverLocationRequest.getLongitude(),driverLocationRequest.getLatitude());


        //opsForGeo gives us access to all special radius command in java
        redisTemplate.opsForGeo().add(
                DRIVERS_GEO_KEY,
                driverPoint,
                driverLocationRequest.getDriverId()
        );

        log.info("location updated for dirver {} : ",driverLocationRequest.getDriverId());

    }

    public  List<NearByDriverResponse> findNearByDrivers(double latitude, double longitude, double radiusInKm) {
        log.info("findidg dirvers near lat : {} withing {} km" , latitude,longitude,radiusInKm);

        Circle searchArea = new Circle(
                new Point (longitude,latitude),new Distance(radiusInKm , Metrics.KILOMETERS)
        );
        GeoResults<RedisGeoCommands.GeoLocation<String>> results =
                redisTemplate.opsForGeo().radius(
                        DRIVERS_GEO_KEY,
                        searchArea,
                        RedisGeoCommands.GeoRadiusCommandArgs.newGeoRadiusArgs()
                                .includeCoordinates()
                                .includeDistance()
                                .sortAscending()
                                .limit(10)
                );
        List<NearByDriverResponse> nearbyDrivers = new ArrayList<>();
        if(results != null){
            results.getContent().forEach(result -> {
                RedisGeoCommands.GeoLocation<String> location = result.getContent();
                nearbyDrivers.add(new NearByDriverResponse(
                        location.getName(),
                        location.getPoint().getY(),
                        location.getPoint().getX(),
                        result.getDistance().getValue()
                ));
            });
        }
        log.info("Found {} drivers nearby", nearbyDrivers.size());
        return nearbyDrivers;

    }


    public void removeDriver(String driverId) {
        log.info("Removing driver: {}", driverId);
        redisTemplate.opsForGeo().remove(DRIVERS_GEO_KEY, driverId);
    }
}
