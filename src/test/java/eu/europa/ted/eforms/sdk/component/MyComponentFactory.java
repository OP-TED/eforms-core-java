package eu.europa.ted.eforms.sdk.component;

import eu.europa.ted.eforms.sdk.SdkVersion;

class MyComponentFactory extends SdkComponentFactory {

  @Override
  protected <T> T getComponentImpl(SdkVersion sdkVersion, SdkComponentType componentType, Class<T> intf,
      Object... initArgs) throws InstantiationException {
    return super.getComponentImpl(sdkVersion, componentType, intf, initArgs);
  }

  @Override
  protected <T> T getComponentImpl(SdkVersion sdkVersion, SdkComponentType componentType,
      String qualifier, Class<T> intf, Object... initArgs) throws InstantiationException {
    return super.getComponentImpl(sdkVersion, componentType, qualifier, intf, initArgs);
  }
}