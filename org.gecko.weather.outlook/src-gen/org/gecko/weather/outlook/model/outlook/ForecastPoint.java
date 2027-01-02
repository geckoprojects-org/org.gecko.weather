/*
 * Copyright (c) 2012 - 2026 Data In Motion and others.
 * All rights reserved.
 * 
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 * 
 * SPDX-License-Identifier: EPL-2.0
 * 
 * Contributors:
 *      Data In Motion - initial API and implementation
 */
package org.gecko.weather.outlook.model.outlook;

import java.util.Date;

import org.eclipse.emf.ecore.EObject;

import org.osgi.annotation.versioning.ProviderType;

/**
 * <!-- begin-user-doc -->
 * A representation of the model object '<em><b>Forecast Point</b></em>'.
 * <!-- end-user-doc -->
 *
 * <!-- begin-model-doc -->
 * What a compared station forecasts for one hour. Units and times as in HourOutlook.
 * <!-- end-model-doc -->
 *
 * <p>
 * The following features are supported:
 * </p>
 * <ul>
 *   <li>{@link org.gecko.weather.outlook.model.outlook.ForecastPoint#getTime <em>Time</em>}</li>
 *   <li>{@link org.gecko.weather.outlook.model.outlook.ForecastPoint#getTemperature <em>Temperature</em>}</li>
 *   <li>{@link org.gecko.weather.outlook.model.outlook.ForecastPoint#getGlobalRadiation <em>Global Radiation</em>}</li>
 * </ul>
 *
 * @see org.gecko.weather.outlook.model.outlook.OutlookPackage#getForecastPoint()
 * @model
 * @generated
 */
@ProviderType
public interface ForecastPoint extends EObject {
	/**
	 * Returns the value of the '<em><b>Time</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the value of the '<em>Time</em>' attribute.
	 * @see #setTime(Date)
	 * @see org.gecko.weather.outlook.model.outlook.OutlookPackage#getForecastPoint_Time()
	 * @model
	 * @generated
	 */
	Date getTime();

	/**
	 * Sets the value of the '{@link org.gecko.weather.outlook.model.outlook.ForecastPoint#getTime <em>Time</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Time</em>' attribute.
	 * @see #getTime()
	 * @generated
	 */
	void setTime(Date value);

	/**
	 * Returns the value of the '<em><b>Temperature</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the value of the '<em>Temperature</em>' attribute.
	 * @see #isSetTemperature()
	 * @see #unsetTemperature()
	 * @see #setTemperature(double)
	 * @see org.gecko.weather.outlook.model.outlook.OutlookPackage#getForecastPoint_Temperature()
	 * @model unsettable="true"
	 * @generated
	 */
	double getTemperature();

	/**
	 * Sets the value of the '{@link org.gecko.weather.outlook.model.outlook.ForecastPoint#getTemperature <em>Temperature</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Temperature</em>' attribute.
	 * @see #isSetTemperature()
	 * @see #unsetTemperature()
	 * @see #getTemperature()
	 * @generated
	 */
	void setTemperature(double value);

	/**
	 * Unsets the value of the '{@link org.gecko.weather.outlook.model.outlook.ForecastPoint#getTemperature <em>Temperature</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #isSetTemperature()
	 * @see #getTemperature()
	 * @see #setTemperature(double)
	 * @generated
	 */
	void unsetTemperature();

	/**
	 * Returns whether the value of the '{@link org.gecko.weather.outlook.model.outlook.ForecastPoint#getTemperature <em>Temperature</em>}' attribute is set.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return whether the value of the '<em>Temperature</em>' attribute is set.
	 * @see #unsetTemperature()
	 * @see #getTemperature()
	 * @see #setTemperature(double)
	 * @generated
	 */
	boolean isSetTemperature();

	/**
	 * Returns the value of the '<em><b>Global Radiation</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the value of the '<em>Global Radiation</em>' attribute.
	 * @see #isSetGlobalRadiation()
	 * @see #unsetGlobalRadiation()
	 * @see #setGlobalRadiation(double)
	 * @see org.gecko.weather.outlook.model.outlook.OutlookPackage#getForecastPoint_GlobalRadiation()
	 * @model unsettable="true"
	 * @generated
	 */
	double getGlobalRadiation();

	/**
	 * Sets the value of the '{@link org.gecko.weather.outlook.model.outlook.ForecastPoint#getGlobalRadiation <em>Global Radiation</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Global Radiation</em>' attribute.
	 * @see #isSetGlobalRadiation()
	 * @see #unsetGlobalRadiation()
	 * @see #getGlobalRadiation()
	 * @generated
	 */
	void setGlobalRadiation(double value);

	/**
	 * Unsets the value of the '{@link org.gecko.weather.outlook.model.outlook.ForecastPoint#getGlobalRadiation <em>Global Radiation</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #isSetGlobalRadiation()
	 * @see #getGlobalRadiation()
	 * @see #setGlobalRadiation(double)
	 * @generated
	 */
	void unsetGlobalRadiation();

	/**
	 * Returns whether the value of the '{@link org.gecko.weather.outlook.model.outlook.ForecastPoint#getGlobalRadiation <em>Global Radiation</em>}' attribute is set.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return whether the value of the '<em>Global Radiation</em>' attribute is set.
	 * @see #unsetGlobalRadiation()
	 * @see #getGlobalRadiation()
	 * @see #setGlobalRadiation(double)
	 * @generated
	 */
	boolean isSetGlobalRadiation();

} // ForecastPoint
