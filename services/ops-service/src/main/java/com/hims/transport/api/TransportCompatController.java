package com.hims.transport.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.hims.transport.application.FleetService;
import com.hims.transport.application.VehicleRequestService;
import com.hims.transport.domain.model.FuelStationDetails;
import com.hims.transport.domain.model.Vehicle;
import com.hims.transport.domain.model.VehicleMaintenance;
import com.hims.transport.domain.model.VehicleRequest;
import com.hims.transport.domain.repository.VehicleRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;

/**
 * M21 Transport UI route compatibility layer bridging frontend paths
 * (/api/v1/fuel-logs, /api/v1/maintenance, /api/v1/vehicle-requests,
 * /api/v1/transport/vehicles/{id}/allocate|in|out) directly to FleetService
 * and VehicleRequestService.
 */
@RestController
@RequestMapping("/api/v1")
public class TransportCompatController {

    private final FleetService fleetService;
    private final VehicleRequestService requestService;
    private final VehicleRepository vehicleRepository;

    public TransportCompatController(
            FleetService fleetService,
            VehicleRequestService requestService,
            VehicleRepository vehicleRepository) {
        this.fleetService = fleetService;
        this.requestService = requestService;
        this.vehicleRepository = vehicleRepository;
    }

    @GetMapping("/fuel-logs")
    public List<FuelStationDetails> listFuelLogs(
            @RequestParam(required = false) Long unitId,
            @RequestParam(required = false) Long vehicleId) {
        return fleetService.listFuel(unitId, null, null, null, vehicleId);
    }

    @PostMapping("/fuel-logs")
    public ResponseEntity<FuelStationDetails> addFuelLog(
            @RequestBody(required = false) JsonNode body,
            @RequestParam(required = false) Long unitId) {
        return ResponseEntity.status(HttpStatus.CREATED).body(fleetService.addFuel(body, unitId));
    }

    @GetMapping("/maintenance")
    public List<VehicleMaintenance> listMaintenance(
            @RequestParam(required = false) Long unitId,
            @RequestParam(required = false) Long vehicleId) {
        return fleetService.listMaintenance(unitId, null, null, null, vehicleId);
    }

    @PostMapping("/maintenance")
    public ResponseEntity<VehicleMaintenance> addMaintenance(
            @RequestBody(required = false) JsonNode body,
            @RequestParam(required = false) Long unitId) {
        return ResponseEntity.status(HttpStatus.CREATED).body(fleetService.addMaintenance(body, unitId));
    }

    @RequestMapping(value = "/maintenance/{id}/approve", method = {RequestMethod.POST, RequestMethod.PATCH})
    public VehicleMaintenance approveMaintenance(@PathVariable long id) {
        return fleetService.approveMaintenance(id);
    }

    @GetMapping("/vehicle-requests")
    public List<VehicleRequest> listVehicleRequests(@RequestParam(required = false) Long unitId) {
        return requestService.listRequests(unitId, null, null, null, null, null);
    }

    @PostMapping("/vehicle-requests")
    public ResponseEntity<VehicleRequest> createVehicleRequest(
            @RequestBody(required = false) JsonNode body,
            @RequestParam(required = false) Long unitId) {
        return ResponseEntity.status(HttpStatus.CREATED).body(requestService.raiseRequest(body, unitId));
    }

    @PostMapping("/transport/vehicles/{id}/allocate")
    public Vehicle allocateVehicle(@PathVariable long id) {
        return setVehicleAvailability(id, false);
    }

    @PostMapping("/transport/vehicles/{id}/out")
    public Vehicle markVehicleOut(@PathVariable long id) {
        return setVehicleAvailability(id, false);
    }

    @PostMapping("/transport/vehicles/{id}/in")
    public Vehicle markVehicleIn(@PathVariable long id) {
        return setVehicleAvailability(id, true);
    }

    private Vehicle setVehicleAvailability(long id, boolean available) {
        Vehicle v = fleetService.getVehicle(id);
        v.setIsAvailable(available);
        v.setUpdatedDatetime(Timestamp.from(Instant.now()));
        return vehicleRepository.save(v);
    }
}
