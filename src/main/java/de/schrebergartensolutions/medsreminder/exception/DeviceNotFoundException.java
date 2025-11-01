package de.schrebergartensolutions.medsreminder.exception;

public class DeviceNotFoundException extends RuntimeException {

  private static final long serialVersionUID = 1L;

  public DeviceNotFoundException(String publicId) {
    super("Device not found for public id " + publicId);
  }
}
