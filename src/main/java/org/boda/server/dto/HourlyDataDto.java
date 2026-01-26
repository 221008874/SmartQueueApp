package org.boda.server.dto;

public class HourlyDataDto {
    private int hour;
    private int count;

    // Constructors
    public HourlyDataDto() {}
    public HourlyDataDto(int hour, int count) {
        this.hour = hour;
        this.count = count;
    }

    // Getters and Setters
    public int getHour() { return hour; }
    public void setHour(int hour) { this.hour = hour; }

    public int getCount() { return count; }
    public void setCount(int count) { this.count = count; }
}