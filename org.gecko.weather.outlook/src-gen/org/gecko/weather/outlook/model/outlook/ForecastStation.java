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

import org.eclipse.emf.common.util.EList;

import org.eclipse.emf.ecore.EObject;

import org.osgi.annotation.versioning.ProviderType;

/**
 * <!-- begin-user-doc -->
 * A representation of the model object '<em><b>Forecast Station</b></em>'.
 * <!-- end-user-doc -->
 *
 * <!-- begin-model-doc -->
 * A station the forecast service issues a forecast for, at one site.
 * <!-- end-model-doc -->
 *
 * <p>
 * The following features are supported:
 * </p>
 * <ul>
 *   <li>{@link org.gecko.weather.outlook.model.outlook.ForecastStation#getProviderId <em>Provider Id</em>}</li>
 *   <li>{@link org.gecko.weather.outlook.model.outlook.ForecastStation#getProductId <em>Product Id</em>}</li>
 *   <li>{@link org.gecko.weather.outlook.model.outlook.ForecastStation#getStationId <em>Station Id</em>}</li>
 *   <li>{@link org.gecko.weather.outlook.model.outlook.ForecastStation#getName <em>Name</em>}</li>
 *   <li>{@link org.gecko.weather.outlook.model.outlook.ForecastStation#getDistanceMeters <em>Distance Meters</em>}</li>
 *   <li>{@link org.gecko.weather.outlook.model.outlook.ForecastStation#getIssuedAt <em>Issued At</em>}</li>
 *   <li>{@link org.gecko.weather.outlook.model.outlook.ForecastStation#getFetchedAt <em>Fetched At</em>}</li>
 *   <li>{@link org.gecko.weather.outlook.model.outlook.ForecastStation#isCompared <em>Compared</em>}</li>
 *   <li>{@link org.gecko.weather.outlook.model.outlook.ForecastStation#getPoints <em>Points</em>}</li>
 * </ul>
 *
 * @see org.gecko.weather.outlook.model.outlook.OutlookPackage#getForecastStation()
 * @model
 * @generated
 */
@ProviderType
public interface ForecastStation extends EObject {
	/**
	 * Returns the value of the '<em><b>Provider Id</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the value of the '<em>Provider Id</em>' attribute.
	 * @see #setProviderId(String)
	 * @see org.gecko.weather.outlook.model.outlook.OutlookPackage#getForecastStation_ProviderId()
	 * @model
	 * @generated
	 */
	String getProviderId();

	/**
	 * Sets the value of the '{@link org.gecko.weather.outlook.model.outlook.ForecastStation#getProviderId <em>Provider Id</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Provider Id</em>' attribute.
	 * @see #getProviderId()
	 * @generated
	 */
	void setProviderId(String value);

	/**
	 * Returns the value of the '<em><b>Product Id</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the value of the '<em>Product Id</em>' attribute.
	 * @see #setProductId(String)
	 * @see org.gecko.weather.outlook.model.outlook.OutlookPackage#getForecastStation_ProductId()
	 * @model
	 * @generated
	 */
	String getProductId();

	/**
	 * Sets the value of the '{@link org.gecko.weather.outlook.model.outlook.ForecastStation#getProductId <em>Product Id</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Product Id</em>' attribute.
	 * @see #getProductId()
	 * @generated
	 */
	void setProductId(String value);

	/**
	 * Returns the value of the '<em><b>Station Id</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the value of the '<em>Station Id</em>' attribute.
	 * @see #setStationId(String)
	 * @see org.gecko.weather.outlook.model.outlook.OutlookPackage#getForecastStation_StationId()
	 * @model
	 * @generated
	 */
	String getStationId();

	/**
	 * Sets the value of the '{@link org.gecko.weather.outlook.model.outlook.ForecastStation#getStationId <em>Station Id</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Station Id</em>' attribute.
	 * @see #getStationId()
	 * @generated
	 */
	void setStationId(String value);

	/**
	 * Returns the value of the '<em><b>Name</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the value of the '<em>Name</em>' attribute.
	 * @see #setName(String)
	 * @see org.gecko.weather.outlook.model.outlook.OutlookPackage#getForecastStation_Name()
	 * @model
	 * @generated
	 */
	String getName();

	/**
	 * Sets the value of the '{@link org.gecko.weather.outlook.model.outlook.ForecastStation#getName <em>Name</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Name</em>' attribute.
	 * @see #getName()
	 * @generated
	 */
	void setName(String value);

	/**
	 * Returns the value of the '<em><b>Distance Meters</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the value of the '<em>Distance Meters</em>' attribute.
	 * @see #isSetDistanceMeters()
	 * @see #unsetDistanceMeters()
	 * @see #setDistanceMeters(double)
	 * @see org.gecko.weather.outlook.model.outlook.OutlookPackage#getForecastStation_DistanceMeters()
	 * @model unsettable="true"
	 * @generated
	 */
	double getDistanceMeters();

	/**
	 * Sets the value of the '{@link org.gecko.weather.outlook.model.outlook.ForecastStation#getDistanceMeters <em>Distance Meters</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Distance Meters</em>' attribute.
	 * @see #isSetDistanceMeters()
	 * @see #unsetDistanceMeters()
	 * @see #getDistanceMeters()
	 * @generated
	 */
	void setDistanceMeters(double value);

	/**
	 * Unsets the value of the '{@link org.gecko.weather.outlook.model.outlook.ForecastStation#getDistanceMeters <em>Distance Meters</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #isSetDistanceMeters()
	 * @see #getDistanceMeters()
	 * @see #setDistanceMeters(double)
	 * @generated
	 */
	void unsetDistanceMeters();

	/**
	 * Returns whether the value of the '{@link org.gecko.weather.outlook.model.outlook.ForecastStation#getDistanceMeters <em>Distance Meters</em>}' attribute is set.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return whether the value of the '<em>Distance Meters</em>' attribute is set.
	 * @see #unsetDistanceMeters()
	 * @see #getDistanceMeters()
	 * @see #setDistanceMeters(double)
	 * @generated
	 */
	boolean isSetDistanceMeters();

	/**
	 * Returns the value of the '<em><b>Issued At</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * When its forecast was issued. Absent while there is none.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Issued At</em>' attribute.
	 * @see #setIssuedAt(Date)
	 * @see org.gecko.weather.outlook.model.outlook.OutlookPackage#getForecastStation_IssuedAt()
	 * @model
	 * @generated
	 */
	Date getIssuedAt();

	/**
	 * Sets the value of the '{@link org.gecko.weather.outlook.model.outlook.ForecastStation#getIssuedAt <em>Issued At</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Issued At</em>' attribute.
	 * @see #getIssuedAt()
	 * @generated
	 */
	void setIssuedAt(Date value);

	/**
	 * Returns the value of the '<em><b>Fetched At</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * When its forecast was fetched from its source. It stands still while nothing newer arrives.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Fetched At</em>' attribute.
	 * @see #setFetchedAt(Date)
	 * @see org.gecko.weather.outlook.model.outlook.OutlookPackage#getForecastStation_FetchedAt()
	 * @model
	 * @generated
	 */
	Date getFetchedAt();

	/**
	 * Sets the value of the '{@link org.gecko.weather.outlook.model.outlook.ForecastStation#getFetchedAt <em>Fetched At</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Fetched At</em>' attribute.
	 * @see #getFetchedAt()
	 * @generated
	 */
	void setFetchedAt(Date value);

	/**
	 * Returns the value of the '<em><b>Compared</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * Whether it stands beside the forecast for comparison. Otherwise it is the one the hours rest on, and its values are there.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Compared</em>' attribute.
	 * @see #setCompared(boolean)
	 * @see org.gecko.weather.outlook.model.outlook.OutlookPackage#getForecastStation_Compared()
	 * @model
	 * @generated
	 */
	boolean isCompared();

	/**
	 * Sets the value of the '{@link org.gecko.weather.outlook.model.outlook.ForecastStation#isCompared <em>Compared</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Compared</em>' attribute.
	 * @see #isCompared()
	 * @generated
	 */
	void setCompared(boolean value);

	/**
	 * Returns the value of the '<em><b>Points</b></em>' containment reference list.
	 * The list contents are of type {@link org.gecko.weather.outlook.model.outlook.ForecastPoint}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * Of a compared station: its values in the hours of the outlook that it has any for.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Points</em>' containment reference list.
	 * @see org.gecko.weather.outlook.model.outlook.OutlookPackage#getForecastStation_Points()
	 * @model containment="true"
	 * @generated
	 */
	EList<ForecastPoint> getPoints();

} // ForecastStation
