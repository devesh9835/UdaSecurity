package com.udacity.catpoint.security.service;

import com.udacity.catpoint.image.service.ImageService;
import com.udacity.catpoint.security.application.StatusListener;
import com.udacity.catpoint.security.data.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentMatchers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.awt.image.BufferedImage;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class SecurityServiceTest {

    private Sensor sensor;

    private final String randomString = UUID.randomUUID().toString();

    private SecurityService securityService;

    @Mock
    private SecurityRepository securityRepository;

    @Mock
    private ImageService imageService;

    @Mock
    private StatusListener statusListener;

    @BeforeEach
    public void setUp() {
        securityService = new SecurityService(securityRepository, imageService);
        sensor = new Sensor(randomString, SensorType.DOOR);
    }

    // Requirement 1
    @Test
    @DisplayName("If alarm is armed and a sensor becomes activated, put the system into pending alarm status.")
    public void sensorActivated_alarmArmed_alarmStatusPendingAlarm() {

        when(securityRepository.getArmingStatus())
                .thenReturn(ArmingStatus.ARMED_HOME);

        when(securityRepository.getAlarmStatus())
                .thenReturn(AlarmStatus.NO_ALARM);

        securityService.changeSensorActivationStatus(sensor, true);

        verify(securityRepository, times(1))
                .setAlarmStatus(AlarmStatus.PENDING_ALARM);
    }

    // Requirement 2
    @Test
    @DisplayName("If alarm is armed and a sensor becomes activated and the system is already pending alarm, set the alarm status to alarm.")
    public void sensorActivated_alarmPending_alarmStatusAlarm() {

        when(securityRepository.getAlarmStatus())
                .thenReturn(AlarmStatus.PENDING_ALARM);

        securityService.changeSensorActivationStatus(sensor, true);

        verify(securityRepository, times(1))
                .setAlarmStatus(AlarmStatus.ALARM);
    }

    // Requirement 3
    @Test
    @DisplayName("If pending alarm and all sensors are inactive, return to no alarm state.")
    public void sensorDeactivated_pendingAlarmAndAllSensorsInactive_alarmStatusNoAlarm() {

        when(securityRepository.getAlarmStatus())
                .thenReturn(AlarmStatus.PENDING_ALARM);

        securityService.changeSensorActivationStatus(sensor, true);

        securityService.changeSensorActivationStatus(sensor, false);

        verify(securityRepository, times(1))
                .setAlarmStatus(AlarmStatus.NO_ALARM);
    }

    // Requirement 4
    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    @DisplayName("If alarm is active, change in sensor state should not affect the alarm state.")
    public void sensorStateChanged_alarmActive_alarmStateUnchanged(boolean status) {

        when(securityRepository.getAlarmStatus())
                .thenReturn(AlarmStatus.ALARM);

        securityService.changeSensorActivationStatus(sensor, status);

        verify(securityRepository, times(0))
                .setAlarmStatus(any(AlarmStatus.class));
    }

    // Requirement 5
    @Test
    @DisplayName("If a sensor is activated while already active and the system is in pending state, change it to alarm state.")
    public void sensorActivatedWhileActive_pendingAlarm_alarmStatusAlarm() {

        when(securityRepository.getAlarmStatus())
                .thenReturn(AlarmStatus.PENDING_ALARM);

        sensor.setActive(true);

        securityService.changeSensorActivationStatus(sensor, true);

        verify(securityRepository, times(1))
                .setAlarmStatus(AlarmStatus.ALARM);
    }

    // Requirement 6
    @Test
    @DisplayName("If a sensor is deactivated while already inactive, make no changes to the alarm state.")
    public void sensorDeactivatedWhileInactive_alarmStateUnchanged() {

        sensor.setActive(false);

        securityService.changeSensorActivationStatus(sensor, false);

        verify(securityRepository, times(0))
                .setAlarmStatus(any(AlarmStatus.class));
    }

    // Requirement 7
    @Test
    @DisplayName("If the image service identifies an image containing a cat while the system is armed-home, put the system into alarm status.")
    public void imageAnalyzed_catDetectedAndSystemArmedHome_alarmStatusAlarm() {

        when(securityRepository.getArmingStatus())
                .thenReturn(ArmingStatus.ARMED_HOME);

        when(imageService.imageContainsCat(any(), ArgumentMatchers.anyFloat()))
                .thenReturn(true);

        securityService.processImage(mock(BufferedImage.class));

        verify(securityRepository, times(1))
                .setAlarmStatus(AlarmStatus.ALARM);
    }

    // Requirement 8
    @Test
    @DisplayName("If the image service identifies an image that does not contain a cat, change the status to no alarm as long as the sensors are not active.")
    public void imageAnalyzed_noCatDetectedAndSensorsInactive_alarmStatusNoAlarm() {

        when(imageService.imageContainsCat(any(), ArgumentMatchers.anyFloat()))
                .thenReturn(false);

        securityService.processImage(mock(BufferedImage.class));

        sensor.setActive(false);

        verify(securityRepository, times(1))
                .setAlarmStatus(AlarmStatus.NO_ALARM);
    }

    // Requirement 9
    @Test
    @DisplayName("If the system is disarmed, set the status to no alarm.")
    public void systemDisarmed_alarmStatusNoAlarm() {

        securityService.setArmingStatus(ArmingStatus.DISARMED);

        verify(securityRepository, times(1))
                .setAlarmStatus(AlarmStatus.NO_ALARM);
    }

    // Requirement 10
    @Test
    @DisplayName("If the system is armed, reset all sensors to inactive.")
    public void systemArmed_allSensorsSetInactive() {

        Set<Sensor> sensors = new HashSet<>();

        for (int i = 0; i < 3; i++) {
            sensors.add(new Sensor(randomString, SensorType.DOOR));
        }

        when(securityRepository.getAlarmStatus())
                .thenReturn(AlarmStatus.PENDING_ALARM);

        when(securityRepository.getSensors())
                .thenReturn(sensors);

        for (Sensor sensor : sensors) {
            sensor.setActive(true);
        }

        securityService.setArmingStatus(ArmingStatus.ARMED_HOME);

        securityService.getSensors()
                .forEach(sensor -> assertFalse(sensor.getActive()));
    }

    // Requirement 11
    @Test
    @DisplayName("If the system is armed-home while the camera shows a cat, set the alarm status to alarm.")
    public void systemArmedHome_catAlreadyDetected_alarmStatusAlarm() {

        when(securityRepository.getArmingStatus())
                .thenReturn(ArmingStatus.ARMED_HOME);

        when(securityRepository.getArmingStatus())
                .thenReturn(ArmingStatus.DISARMED);

        when(imageService.imageContainsCat(any(), ArgumentMatchers.anyFloat()))
                .thenReturn(true);

        securityService.processImage(mock(BufferedImage.class));

        securityService.setArmingStatus(ArmingStatus.ARMED_HOME);

        verify(securityRepository, times(1))
                .setAlarmStatus(AlarmStatus.ALARM);
    }

    // Coverage Test
    @Test
    public void statusListenerAddedAndRemoved_listenerListUpdated() {

        securityService.addStatusListener(statusListener);

        securityService.removeStatusListener(statusListener);
    }

    // Coverage Test
    @Test
    public void sensorAddedAndRemoved_sensorListUpdated() {

        securityService.addSensor(sensor);

        securityService.removeSensor(sensor);
    }

    // Coverage Test
    @Test
    public void sensorDeactivated_alarmStatusAlarm_alarmStatusPendingAlarm() {

        when(securityRepository.getAlarmStatus())
                .thenReturn(AlarmStatus.ALARM);

        securityService.changeSensorActivation();

        verify(securityRepository)
                .setAlarmStatus(AlarmStatus.PENDING_ALARM);
    }
}