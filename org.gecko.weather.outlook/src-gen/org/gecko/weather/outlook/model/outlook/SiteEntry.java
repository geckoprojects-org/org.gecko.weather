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
 * A representation of the model object '<em><b>Site Entry</b></em>'.
 * <!-- end-user-doc -->
 *
 * <p>
 * The following features are supported:
 * </p>
 * <ul>
 *   <li>{@link org.gecko.weather.outlook.model.outlook.SiteEntry#getId <em>Id</em>}</li>
 *   <li>{@link org.gecko.weather.outlook.model.outlook.SiteEntry#getName <em>Name</em>}</li>
 *   <li>{@link org.gecko.weather.outlook.model.outlook.SiteEntry#getLatitude <em>Latitude</em>}</li>
 *   <li>{@link org.gecko.weather.outlook.model.outlook.SiteEntry#getLongitude <em>Longitude</em>}</li>
 *   <li>{@link org.gecko.weather.outlook.model.outlook.SiteEntry#getTimeZone <em>Time Zone</em>}</li>
 *   <li>{@link org.gecko.weather.outlook.model.outlook.SiteEntry#getConnection <em>Connection</em>}</li>
 *   <li>{@link org.gecko.weather.outlook.model.outlook.SiteEntry#isOwnConnection <em>Own Connection</em>}</li>
 *   <li>{@link org.gecko.weather.outlook.model.outlook.SiteEntry#getLastContact <em>Last Contact</em>}</li>
 *   <li>{@link org.gecko.weather.outlook.model.outlook.SiteEntry#getKeptUntil <em>Kept Until</em>}</li>
 * </ul>
 *
 * @see org.gecko.weather.outlook.model.outlook.OutlookPackage#getSiteEntry()
 * @model
 * @generated
 */
@ProviderType
public interface SiteEntry extends EObject {
	/**
	 * Returns the value of the '<em><b>Id</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the value of the '<em>Id</em>' attribute.
	 * @see #setId(String)
	 * @see org.gecko.weather.outlook.model.outlook.OutlookPackage#getSiteEntry_Id()
	 * @model
	 * @generated
	 */
	String getId();

	/**
	 * Sets the value of the '{@link org.gecko.weather.outlook.model.outlook.SiteEntry#getId <em>Id</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Id</em>' attribute.
	 * @see #getId()
	 * @generated
	 */
	void setId(String value);

	/**
	 * Returns the value of the '<em><b>Name</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the value of the '<em>Name</em>' attribute.
	 * @see #setName(String)
	 * @see org.gecko.weather.outlook.model.outlook.OutlookPackage#getSiteEntry_Name()
	 * @model
	 * @generated
	 */
	String getName();

	/**
	 * Sets the value of the '{@link org.gecko.weather.outlook.model.outlook.SiteEntry#getName <em>Name</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Name</em>' attribute.
	 * @see #getName()
	 * @generated
	 */
	void setName(String value);

	/**
	 * Returns the value of the '<em><b>Latitude</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the value of the '<em>Latitude</em>' attribute.
	 * @see #setLatitude(double)
	 * @see org.gecko.weather.outlook.model.outlook.OutlookPackage#getSiteEntry_Latitude()
	 * @model
	 * @generated
	 */
	double getLatitude();

	/**
	 * Sets the value of the '{@link org.gecko.weather.outlook.model.outlook.SiteEntry#getLatitude <em>Latitude</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Latitude</em>' attribute.
	 * @see #getLatitude()
	 * @generated
	 */
	void setLatitude(double value);

	/**
	 * Returns the value of the '<em><b>Longitude</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the value of the '<em>Longitude</em>' attribute.
	 * @see #setLongitude(double)
	 * @see org.gecko.weather.outlook.model.outlook.OutlookPackage#getSiteEntry_Longitude()
	 * @model
	 * @generated
	 */
	double getLongitude();

	/**
	 * Sets the value of the '{@link org.gecko.weather.outlook.model.outlook.SiteEntry#getLongitude <em>Longitude</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Longitude</em>' attribute.
	 * @see #getLongitude()
	 * @generated
	 */
	void setLongitude(double value);

	/**
	 * Returns the value of the '<em><b>Time Zone</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the value of the '<em>Time Zone</em>' attribute.
	 * @see #setTimeZone(String)
	 * @see org.gecko.weather.outlook.model.outlook.OutlookPackage#getSiteEntry_TimeZone()
	 * @model
	 * @generated
	 */
	String getTimeZone();

	/**
	 * Sets the value of the '{@link org.gecko.weather.outlook.model.outlook.SiteEntry#getTimeZone <em>Time Zone</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Time Zone</em>' attribute.
	 * @see #getTimeZone()
	 * @generated
	 */
	void setTimeZone(String value);

	/**
	 * Returns the value of the '<em><b>Connection</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * How the connection this site's forecast comes through was last found, as in SiteDirectory. Absent where nothing is fetched from another server.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Connection</em>' attribute.
	 * @see #setConnection(String)
	 * @see org.gecko.weather.outlook.model.outlook.OutlookPackage#getSiteEntry_Connection()
	 * @model
	 * @generated
	 */
	String getConnection();

	/**
	 * Sets the value of the '{@link org.gecko.weather.outlook.model.outlook.SiteEntry#getConnection <em>Connection</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Connection</em>' attribute.
	 * @see #getConnection()
	 * @generated
	 */
	void setConnection(String value);

	/**
	 * Returns the value of the '<em><b>Own Connection</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * Whether that is the caller's own connection and not the one everybody shares.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Own Connection</em>' attribute.
	 * @see #setOwnConnection(boolean)
	 * @see org.gecko.weather.outlook.model.outlook.OutlookPackage#getSiteEntry_OwnConnection()
	 * @model
	 * @generated
	 */
	boolean isOwnConnection();

	/**
	 * Sets the value of the '{@link org.gecko.weather.outlook.model.outlook.SiteEntry#isOwnConnection <em>Own Connection</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Own Connection</em>' attribute.
	 * @see #isOwnConnection()
	 * @generated
	 */
	void setOwnConnection(boolean value);

	/**
	 * Returns the value of the '<em><b>Last Contact</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * When the weather server last answered through it.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Last Contact</em>' attribute.
	 * @see #setLastContact(Date)
	 * @see org.gecko.weather.outlook.model.outlook.OutlookPackage#getSiteEntry_LastContact()
	 * @model
	 * @generated
	 */
	Date getLastContact();

	/**
	 * Sets the value of the '{@link org.gecko.weather.outlook.model.outlook.SiteEntry#getLastContact <em>Last Contact</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Last Contact</em>' attribute.
	 * @see #getLastContact()
	 * @generated
	 */
	void setLastContact(Date value);

	/**
	 * Returns the value of the '<em><b>Kept Until</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * While that connection's access is refused: when this site is deleted here, unless the access is accepted before.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Kept Until</em>' attribute.
	 * @see #setKeptUntil(Date)
	 * @see org.gecko.weather.outlook.model.outlook.OutlookPackage#getSiteEntry_KeptUntil()
	 * @model
	 * @generated
	 */
	Date getKeptUntil();

	/**
	 * Sets the value of the '{@link org.gecko.weather.outlook.model.outlook.SiteEntry#getKeptUntil <em>Kept Until</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Kept Until</em>' attribute.
	 * @see #getKeptUntil()
	 * @generated
	 */
	void setKeptUntil(Date value);

} // SiteEntry
