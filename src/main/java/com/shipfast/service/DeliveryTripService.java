package com.shipfast.service;

import com.shipfast.domain.DeliveryTrip;
import com.shipfast.domain.TripStatus;
import com.shipfast.domain.Vehicle;
import com.shipfast.dto.CreateTripRequest;
import com.shipfast.exception.InsufficientCapacityException;
import com.shipfast.repository.DeliveryTripRepository;
import com.shipfast.repository.VehicleRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class DeliveryTripService {

    private final DeliveryTripRepository tripRepository;
    private final VehicleRepository vehicleRepository;

    public DeliveryTripService(DeliveryTripRepository tripRepository, VehicleRepository vehicleRepository) {
        this.tripRepository = tripRepository;
        this.vehicleRepository = vehicleRepository;
    }

    @Transactional
    public DeliveryTrip createTrip(CreateTripRequest request) {
        if (request.vehicleId() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Vehicle id cannot be null");
        }

        if (request.destination() == null || request.destination().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Destination cannot be null or empty");
        }

        if (request.distanceKm() == null || request.distanceKm() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Distance must be greater than 0");
        }

        if (request.cargoWeightKg() == null || request.cargoWeightKg() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cargo weight must be greater than 0");
        }

        Vehicle vehicle = vehicleRepository
                .findById(request.vehicleId())
                .orElseThrow(
                        () -> new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Vehicle not found with id " + request.vehicleId()));

        if (request.cargoWeightKg() > vehicle.getMaxCapacityKg()) {
            throw new InsufficientCapacityException("Cargo weight exceeds vehicle maximum capacity");
        }

        DeliveryTrip trip = new DeliveryTrip();
        trip.setVehicle(vehicle);
        trip.setDestination(request.destination().trim());
        trip.setCargoWeightKg(request.cargoWeightKg());
        trip.setDistanceKm(request.distanceKm());
        trip.setStatus(TripStatus.PENDING);

        return tripRepository.save(trip);
    }

    @Transactional
    public DeliveryTrip completeTrip(Long tripId) {
        DeliveryTrip trip = tripRepository
                .findById(tripId)
                .orElseThrow(
                        () -> new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Trip not found with id " + tripId));

        double fuelConsumption = trip.getDistanceKm() / trip.getVehicle().getFuelEfficiency();

        trip.setFuelConsumptionLiters(fuelConsumption);
        trip.setStatus(TripStatus.COMPLETED);

        return tripRepository.save(trip);
    }

    public List<DeliveryTrip> getAllTrips() {
        return tripRepository.findAll();
    }
}
