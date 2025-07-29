package com.yugo.trip.dto.vehicle;


import com.yugo.trip.entity.enums.FuelType;
import com.yugo.trip.entity.enums.VehicleType;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class VehicleCreateDTO {
    @NotBlank
    private String registrationNumber;

    @NotNull
    private VehicleType vehicleType;

    private String make;
    private String model;

    @Min(1900)
    private Integer year;

    @Min(1)
    private Integer capacity;

    private FuelType fuelType;
}

