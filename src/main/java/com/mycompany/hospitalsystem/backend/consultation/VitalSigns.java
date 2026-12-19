package com.mycompany.hospitalsystem.backend.consultation;

import java.io.Serializable;

public class VitalSigns implements Serializable {
  
  private final double temperature;
  private final int heartRate;
  private final String bloodPressure;
  private final double oxygenLevel;
  private final double weight;
  
  public VitalSigns(double temperature, int heartRate, String bloodPressure, double oxygenLevel, double weight) {
    
    if(!Double.isFinite(temperature))
      throw new IllegalArgumentException("Invalid temperature");
    if(temperature < 30 || temperature > 45) {
      throw new IllegalArgumentException("Temperature must be between 30 and 45 degrees Celsius");
    }

    if(heartRate <= 0 || heartRate > 200) {
      throw new IllegalArgumentException("Heart rate must be greater than 0 and at most 200 beats per minute");
    }

    if(!Double.isFinite(oxygenLevel))
      throw new IllegalArgumentException("Invalid oxygen level");
    if(oxygenLevel < 0 || oxygenLevel > 100) {
      throw new IllegalArgumentException("Oxygen level must be between 0 and 100 percent");
    }

    if(!Double.isFinite(weight))
      throw new IllegalArgumentException("Invalid weight");
    if(weight <= 0 || weight > 500) {
      throw new IllegalArgumentException("Weight must be greater than 0 and at most 500 kilograms");
    }

    if (bloodPressure == null || bloodPressure.isBlank())
        throw new IllegalArgumentException("Blood pressure can't be empty");

    this.temperature = temperature;
    this.heartRate = heartRate;
    this.bloodPressure = bloodPressure.trim();
    this.oxygenLevel = oxygenLevel;
    this.weight = weight;
  }

  public double getTemperature() {
    return temperature;
  }

  public int getHeartRate() {
    return heartRate;
  }

  public String getBloodPressure() {
    return bloodPressure;
  }

  public double getOxygenLevel() {
    return oxygenLevel;
  }

  public double getWeight() {
    return weight;
  }
}
