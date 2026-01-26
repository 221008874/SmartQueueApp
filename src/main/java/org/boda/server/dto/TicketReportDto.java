package org.boda.server.dto;

import java.time.LocalDate;
import java.util.List;

public class TicketReportDto {
    private LocalDate date;
    private int totalTickets;
    private int activeCount;
    private int completedCount;
    private int cancelledCount;
    private List<HourlyDataDto> hourlyData;

    // Constructors
    public TicketReportDto() {}
    public TicketReportDto(LocalDate date) {
        this.date = date;
    }

    // Getters and Setters
    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }

    public int getTotalTickets() { return totalTickets; }
    public void setTotalTickets(int totalTickets) { this.totalTickets = totalTickets; }

    public int getActiveCount() { return activeCount; }
    public void setActiveCount(int activeCount) { this.activeCount = activeCount; }

    public int getCompletedCount() { return completedCount; }
    public void setCompletedCount(int completedCount) { this.completedCount = completedCount; }

    public int getCancelledCount() { return cancelledCount; }
    public void setCancelledCount(int cancelledCount) { this.cancelledCount = cancelledCount; }

    public List<HourlyDataDto> getHourlyData() { return hourlyData; }
    public void setHourlyData(List<HourlyDataDto> hourlyData) { this.hourlyData = hourlyData; }
}