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

import org.eclipse.emf.common.util.EList;

import org.eclipse.emf.ecore.EObject;

import org.osgi.annotation.versioning.ProviderType;

/**
 * <!-- begin-user-doc -->
 * A representation of the model object '<em><b>Site Directory</b></em>'.
 * <!-- end-user-doc -->
 *
 * <!-- begin-model-doc -->
 * The sites an outlook can be asked for.
 * <!-- end-model-doc -->
 *
 * <p>
 * The following features are supported:
 * </p>
 * <ul>
 *   <li>{@link org.gecko.weather.outlook.model.outlook.SiteDirectory#getSites <em>Sites</em>}</li>
 *   <li>{@link org.gecko.weather.outlook.model.outlook.SiteDirectory#getConnection <em>Connection</em>}</li>
 *   <li>{@link org.gecko.weather.outlook.model.outlook.SiteDirectory#getStationName <em>Station Name</em>}</li>
 *   <li>{@link org.gecko.weather.outlook.model.outlook.SiteDirectory#getStationSiteId <em>Station Site Id</em>}</li>
 *   <li>{@link org.gecko.weather.outlook.model.outlook.SiteDirectory#isStationChosen <em>Station Chosen</em>}</li>
 * </ul>
 *
 * @see org.gecko.weather.outlook.model.outlook.OutlookPackage#getSiteDirectory()
 * @model
 * @generated
 */
@ProviderType
public interface SiteDirectory extends EObject {
	/**
	 * Returns the value of the '<em><b>Sites</b></em>' containment reference list.
	 * The list contents are of type {@link org.gecko.weather.outlook.model.outlook.SiteEntry}.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @return the value of the '<em>Sites</em>' containment reference list.
	 * @see org.gecko.weather.outlook.model.outlook.OutlookPackage#getSiteDirectory_Sites()
	 * @model containment="true"
	 * @generated
	 */
	EList<SiteEntry> getSites();

	/**
	 * Returns the value of the '<em><b>Connection</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * How the weather server these sites are fetched from was last found: PENDING, not asked yet; CONNECTED; FAILED, not reached; REFUSED, the access is not accepted. In both cases the sites are the stored ones. Absent where nothing is fetched from another server.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Connection</em>' attribute.
	 * @see #setConnection(String)
	 * @see org.gecko.weather.outlook.model.outlook.OutlookPackage#getSiteDirectory_Connection()
	 * @model
	 * @generated
	 */
	String getConnection();

	/**
	 * Sets the value of the '{@link org.gecko.weather.outlook.model.outlook.SiteDirectory#getConnection <em>Connection</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Connection</em>' attribute.
	 * @see #getConnection()
	 * @generated
	 */
	void setConnection(String value);

	/**
	 * Returns the value of the '<em><b>Station Name</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * What the companion's own weather station is called. Absent where there is none.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Station Name</em>' attribute.
	 * @see #setStationName(String)
	 * @see org.gecko.weather.outlook.model.outlook.OutlookPackage#getSiteDirectory_StationName()
	 * @model
	 * @generated
	 */
	String getStationName();

	/**
	 * Sets the value of the '{@link org.gecko.weather.outlook.model.outlook.SiteDirectory#getStationName <em>Station Name</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Station Name</em>' attribute.
	 * @see #getStationName()
	 * @generated
	 */
	void setStationName(String value);

	/**
	 * Returns the value of the '<em><b>Station Site Id</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The site the station's measurements are shown at; the station's own entry where it stands alone.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Station Site Id</em>' attribute.
	 * @see #setStationSiteId(String)
	 * @see org.gecko.weather.outlook.model.outlook.OutlookPackage#getSiteDirectory_StationSiteId()
	 * @model
	 * @generated
	 */
	String getStationSiteId();

	/**
	 * Sets the value of the '{@link org.gecko.weather.outlook.model.outlook.SiteDirectory#getStationSiteId <em>Station Site Id</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Station Site Id</em>' attribute.
	 * @see #getStationSiteId()
	 * @generated
	 */
	void setStationSiteId(String value);

	/**
	 * Returns the value of the '<em><b>Station Chosen</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * Whether the caller has chosen that site; otherwise it follows from the distance.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Station Chosen</em>' attribute.
	 * @see #setStationChosen(boolean)
	 * @see org.gecko.weather.outlook.model.outlook.OutlookPackage#getSiteDirectory_StationChosen()
	 * @model
	 * @generated
	 */
	boolean isStationChosen();

	/**
	 * Sets the value of the '{@link org.gecko.weather.outlook.model.outlook.SiteDirectory#isStationChosen <em>Station Chosen</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Station Chosen</em>' attribute.
	 * @see #isStationChosen()
	 * @generated
	 */
	void setStationChosen(boolean value);

} // SiteDirectory
