package com.yugo.trip.dto.request;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class EndVehicleTripRequest {
    // Either provide trip ID or let system find active trip
    private UUID tripId;

    // OR provide vehicle+operator to find active trip
    private UUID vehicleId;
    private UUID operatorId;

    private String notes;  // Optional completion notes
}