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
 * A representation of the model object '<em><b>Access</b></em>'.
 * <!-- end-user-doc -->
 *
 * <!-- begin-model-doc -->
 * The access a person has given a companion for the weather server, so that it fetches their sites too.
 * <!-- end-model-doc -->
 *
 * <p>
 * The following features are supported:
 * </p>
 * <ul>
 *   <li>{@link org.gecko.weather.outlook.model.outlook.Access#getClientId <em>Client Id</em>}</li>
 *   <li>{@link org.gecko.weather.outlook.model.outlook.Access#getSecret <em>Secret</em>}</li>
 *   <li>{@link org.gecko.weather.outlook.model.outlook.Access#getConnection <em>Connection</em>}</li>
 *   <li>{@link org.gecko.weather.outlook.model.outlook.Access#getLastContact <em>Last Contact</em>}</li>
 *   <li>{@link org.gecko.weather.outlook.model.outlook.Access#getKeptUntil <em>Kept Until</em>}</li>
 * </ul>
 *
 * @see org.gecko.weather.outlook.model.outlook.OutlookPackage#getAccess()
 * @model
 * @generated
 */
@ProviderType
public interface Access extends EObject {
	/**
	 * Returns the value of the '<em><b>Client Id</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * The client id of the access. Absent when there is none.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Client Id</em>' attribute.
	 * @see #setClientId(String)
	 * @see org.gecko.weather.outlook.model.outlook.OutlookPackage#getAccess_ClientId()
	 * @model
	 * @generated
	 */
	String getClientId();

	/**
	 * Sets the value of the '{@link org.gecko.weather.outlook.model.outlook.Access#getClientId <em>Client Id</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Client Id</em>' attribute.
	 * @see #getClientId()
	 * @generated
	 */
	void setClientId(String value);

	/**
	 * Returns the value of the '<em><b>Secret</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * On the way in only: what a companion was given it never hands out again.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Secret</em>' attribute.
	 * @see #setSecret(String)
	 * @see org.gecko.weather.outlook.model.outlook.OutlookPackage#getAccess_Secret()
	 * @model
	 * @generated
	 */
	String getSecret();

	/**
	 * Sets the value of the '{@link org.gecko.weather.outlook.model.outlook.Access#getSecret <em>Secret</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Secret</em>' attribute.
	 * @see #getSecret()
	 * @generated
	 */
	void setSecret(String value);

	/**
	 * Returns the value of the '<em><b>Connection</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * How the weather server was last found with it: PENDING, CONNECTED, FAILED or REFUSED, as in SiteDirectory.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Connection</em>' attribute.
	 * @see #setConnection(String)
	 * @see org.gecko.weather.outlook.model.outlook.OutlookPackage#getAccess_Connection()
	 * @model
	 * @generated
	 */
	String getConnection();

	/**
	 * Sets the value of the '{@link org.gecko.weather.outlook.model.outlook.Access#getConnection <em>Connection</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Connection</em>' attribute.
	 * @see #getConnection()
	 * @generated
	 */
	void setConnection(String value);

	/**
	 * Returns the value of the '<em><b>Last Contact</b></em>' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * <!-- begin-model-doc -->
	 * When the weather server last answered with this access.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Last Contact</em>' attribute.
	 * @see #setLastContact(Date)
	 * @see org.gecko.weather.outlook.model.outlook.OutlookPackage#getAccess_LastContact()
	 * @model
	 * @generated
	 */
	Date getLastContact();

	/**
	 * Sets the value of the '{@link org.gecko.weather.outlook.model.outlook.Access#getLastContact <em>Last Contact</em>}' attribute.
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
	 * While the access is refused: when what was fetched with it is deleted, unless it is accepted before. Absent if nothing is stored.
	 * <!-- end-model-doc -->
	 * @return the value of the '<em>Kept Until</em>' attribute.
	 * @see #setKeptUntil(Date)
	 * @see org.gecko.weather.outlook.model.outlook.OutlookPackage#getAccess_KeptUntil()
	 * @model
	 * @generated
	 */
	Date getKeptUntil();

	/**
	 * Sets the value of the '{@link org.gecko.weather.outlook.model.outlook.Access#getKeptUntil <em>Kept Until</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @param value the new value of the '<em>Kept Until</em>' attribute.
	 * @see #getKeptUntil()
	 * @generated
	 */
	void setKeptUntil(Date value);

} // Access
