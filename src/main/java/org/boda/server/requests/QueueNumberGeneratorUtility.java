package org.boda.server.requests;

import org.springframework.stereotype.Component;

@Component
public class QueueNumberGeneratorUtility {

    public static String generateQueueNumber(String serviceType, int sequenceNumber) {
        String prefix = getServicePrefix(serviceType);
        return prefix + String.format("%03d", sequenceNumber);
    }

    public static String getServicePrefix(String serviceType) {
        if (serviceType == null) return "G";

        switch (serviceType.toLowerCase()) {
            case "banking":
                return "B";
            case "support":
                return "S";
            case "teller":
                return "T";
            case "loans":
                return "L";
            default:
                return "G";
        }
    }

    public static String getQueueDisplayName(String serviceType) {
        if (serviceType == null) return "General Queue";

        switch (serviceType.toLowerCase()) {
            case "banking":
                return "Banking Queue";
            case "support":
                return "Support Queue";
            case "teller":
                return "Teller Queue";
            case "loans":
                return "Loans Queue";
            default:
                return "General Queue";
        }
    }

    public static int extractSequenceNumber(String queueNumber) {
        if (queueNumber == null || queueNumber.length() <= 1) return 0;
        try {
            return Integer.parseInt(queueNumber.substring(1));
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}