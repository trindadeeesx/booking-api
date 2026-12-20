package com.trindade.booking.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.time.ZoneId;

/**
 * @param zone               time zone of the business; opening hours and dates are read in it
 * @param slotStep           spacing between the start times offered by the availability search
 * @param minimumNotice      how far ahead a customer must book
 * @param cancellationNotice how far ahead a customer may still cancel on their own
 */
@ConfigurationProperties("booking")
public record BookingProperties(ZoneId zone, Duration slotStep, Duration minimumNotice, Duration cancellationNotice) {
}
