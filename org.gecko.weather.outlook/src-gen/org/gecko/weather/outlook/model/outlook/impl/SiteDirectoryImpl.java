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
package org.gecko.weather.outlook.model.outlook.impl;

import java.util.Collection;
import java.util.Date;

import org.eclipse.emf.common.notify.Notification;
import org.eclipse.emf.common.notify.NotificationChain;

import org.eclipse.emf.common.util.EList;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.InternalEObject;

import org.eclipse.emf.ecore.impl.ENotificationImpl;
import org.eclipse.emf.ecore.impl.MinimalEObjectImpl;

import org.eclipse.emf.ecore.util.EObjectContainmentEList;
import org.eclipse.emf.ecore.util.InternalEList;

import org.gecko.weather.outlook.model.outlook.OutlookPackage;
import org.gecko.weather.outlook.model.outlook.SiteDirectory;
import org.gecko.weather.outlook.model.outlook.SiteEntry;

/**
 * <!-- begin-user-doc -->
 * An implementation of the model object '<em><b>Site Directory</b></em>'.
 * <!-- end-user-doc -->
 * <p>
 * The following features are implemented:
 * </p>
 * <ul>
 *   <li>{@link org.gecko.weather.outlook.model.outlook.impl.SiteDirectoryImpl#getSites <em>Sites</em>}</li>
 *   <li>{@link org.gecko.weather.outlook.model.outlook.impl.SiteDirectoryImpl#getConnection <em>Connection</em>}</li>
 *   <li>{@link org.gecko.weather.outlook.model.outlook.impl.SiteDirectoryImpl#getStationName <em>Station Name</em>}</li>
 *   <li>{@link org.gecko.weather.outlook.model.outlook.impl.SiteDirectoryImpl#getStationSiteId <em>Station Site Id</em>}</li>
 *   <li>{@link org.gecko.weather.outlook.model.outlook.impl.SiteDirectoryImpl#isStationChosen <em>Station Chosen</em>}</li>
 *   <li>{@link org.gecko.weather.outlook.model.outlook.impl.SiteDirectoryImpl#getStationActivity <em>Station Activity</em>}</li>
 *   <li>{@link org.gecko.weather.outlook.model.outlook.impl.SiteDirectoryImpl#getStationLastSeen <em>Station Last Seen</em>}</li>
 * </ul>
 *
 * @generated
 */
public class SiteDirectoryImpl extends MinimalEObjectImpl.Container implements SiteDirectory {
	/**
	 * The cached value of the '{@link #getSites() <em>Sites</em>}' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getSites()
	 * @generated
	 * @ordered
	 */
	protected EList<SiteEntry> sites;

	/**
	 * The default value of the '{@link #getConnection() <em>Connection</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getConnection()
	 * @generated
	 * @ordered
	 */
	protected static final String CONNECTION_EDEFAULT = null;

	/**
	 * The cached value of the '{@link #getConnection() <em>Connection</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getConnection()
	 * @generated
	 * @ordered
	 */
	protected String connection = CONNECTION_EDEFAULT;

	/**
	 * The default value of the '{@link #getStationName() <em>Station Name</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getStationName()
	 * @generated
	 * @ordered
	 */
	protected static final String STATION_NAME_EDEFAULT = null;

	/**
	 * The cached value of the '{@link #getStationName() <em>Station Name</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getStationName()
	 * @generated
	 * @ordered
	 */
	protected String stationName = STATION_NAME_EDEFAULT;

	/**
	 * The default value of the '{@link #getStationSiteId() <em>Station Site Id</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getStationSiteId()
	 * @generated
	 * @ordered
	 */
	protected static final String STATION_SITE_ID_EDEFAULT = null;

	/**
	 * The cached value of the '{@link #getStationSiteId() <em>Station Site Id</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getStationSiteId()
	 * @generated
	 * @ordered
	 */
	protected String stationSiteId = STATION_SITE_ID_EDEFAULT;

	/**
	 * The default value of the '{@link #isStationChosen() <em>Station Chosen</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #isStationChosen()
	 * @generated
	 * @ordered
	 */
	protected static final boolean STATION_CHOSEN_EDEFAULT = false;

	/**
	 * The cached value of the '{@link #isStationChosen() <em>Station Chosen</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #isStationChosen()
	 * @generated
	 * @ordered
	 */
	protected boolean stationChosen = STATION_CHOSEN_EDEFAULT;

	/**
	 * The default value of the '{@link #getStationActivity() <em>Station Activity</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getStationActivity()
	 * @generated
	 * @ordered
	 */
	protected static final String STATION_ACTIVITY_EDEFAULT = null;

	/**
	 * The cached value of the '{@link #getStationActivity() <em>Station Activity</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getStationActivity()
	 * @generated
	 * @ordered
	 */
	protected String stationActivity = STATION_ACTIVITY_EDEFAULT;

	/**
	 * The default value of the '{@link #getStationLastSeen() <em>Station Last Seen</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getStationLastSeen()
	 * @generated
	 * @ordered
	 */
	protected static final Date STATION_LAST_SEEN_EDEFAULT = null;

	/**
	 * The cached value of the '{@link #getStationLastSeen() <em>Station Last Seen</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getStationLastSeen()
	 * @generated
	 * @ordered
	 */
	protected Date stationLastSeen = STATION_LAST_SEEN_EDEFAULT;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	protected SiteDirectoryImpl() {
		super();
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	protected EClass eStaticClass() {
		return OutlookPackage.Literals.SITE_DIRECTORY;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EList<SiteEntry> getSites() {
		if (sites == null) {
			sites = new EObjectContainmentEList<SiteEntry>(SiteEntry.class, this, OutlookPackage.SITE_DIRECTORY__SITES);
		}
		return sites;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public String getConnection() {
		return connection;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setConnection(String newConnection) {
		String oldConnection = connection;
		connection = newConnection;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, OutlookPackage.SITE_DIRECTORY__CONNECTION, oldConnection, connection));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public String getStationName() {
		return stationName;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setStationName(String newStationName) {
		String oldStationName = stationName;
		stationName = newStationName;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, OutlookPackage.SITE_DIRECTORY__STATION_NAME, oldStationName, stationName));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public String getStationSiteId() {
		return stationSiteId;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setStationSiteId(String newStationSiteId) {
		String oldStationSiteId = stationSiteId;
		stationSiteId = newStationSiteId;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, OutlookPackage.SITE_DIRECTORY__STATION_SITE_ID, oldStationSiteId, stationSiteId));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public boolean isStationChosen() {
		return stationChosen;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setStationChosen(boolean newStationChosen) {
		boolean oldStationChosen = stationChosen;
		stationChosen = newStationChosen;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, OutlookPackage.SITE_DIRECTORY__STATION_CHOSEN, oldStationChosen, stationChosen));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public String getStationActivity() {
		return stationActivity;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setStationActivity(String newStationActivity) {
		String oldStationActivity = stationActivity;
		stationActivity = newStationActivity;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, OutlookPackage.SITE_DIRECTORY__STATION_ACTIVITY, oldStationActivity, stationActivity));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public Date getStationLastSeen() {
		return stationLastSeen;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setStationLastSeen(Date newStationLastSeen) {
		Date oldStationLastSeen = stationLastSeen;
		stationLastSeen = newStationLastSeen;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, OutlookPackage.SITE_DIRECTORY__STATION_LAST_SEEN, oldStationLastSeen, stationLastSeen));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public NotificationChain eInverseRemove(InternalEObject otherEnd, int featureID, NotificationChain msgs) {
		switch (featureID) {
			case OutlookPackage.SITE_DIRECTORY__SITES:
				return ((InternalEList<?>)getSites()).basicRemove(otherEnd, msgs);
		}
		return super.eInverseRemove(otherEnd, featureID, msgs);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public Object eGet(int featureID, boolean resolve, boolean coreType) {
		switch (featureID) {
			case OutlookPackage.SITE_DIRECTORY__SITES:
				return getSites();
			case OutlookPackage.SITE_DIRECTORY__CONNECTION:
				return getConnection();
			case OutlookPackage.SITE_DIRECTORY__STATION_NAME:
				return getStationName();
			case OutlookPackage.SITE_DIRECTORY__STATION_SITE_ID:
				return getStationSiteId();
			case OutlookPackage.SITE_DIRECTORY__STATION_CHOSEN:
				return isStationChosen();
			case OutlookPackage.SITE_DIRECTORY__STATION_ACTIVITY:
				return getStationActivity();
			case OutlookPackage.SITE_DIRECTORY__STATION_LAST_SEEN:
				return getStationLastSeen();
		}
		return super.eGet(featureID, resolve, coreType);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@SuppressWarnings("unchecked")
	@Override
	public void eSet(int featureID, Object newValue) {
		switch (featureID) {
			case OutlookPackage.SITE_DIRECTORY__SITES:
				getSites().clear();
				getSites().addAll((Collection<? extends SiteEntry>)newValue);
				return;
			case OutlookPackage.SITE_DIRECTORY__CONNECTION:
				setConnection((String)newValue);
				return;
			case OutlookPackage.SITE_DIRECTORY__STATION_NAME:
				setStationName((String)newValue);
				return;
			case OutlookPackage.SITE_DIRECTORY__STATION_SITE_ID:
				setStationSiteId((String)newValue);
				return;
			case OutlookPackage.SITE_DIRECTORY__STATION_CHOSEN:
				setStationChosen((Boolean)newValue);
				return;
			case OutlookPackage.SITE_DIRECTORY__STATION_ACTIVITY:
				setStationActivity((String)newValue);
				return;
			case OutlookPackage.SITE_DIRECTORY__STATION_LAST_SEEN:
				setStationLastSeen((Date)newValue);
				return;
		}
		super.eSet(featureID, newValue);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void eUnset(int featureID) {
		switch (featureID) {
			case OutlookPackage.SITE_DIRECTORY__SITES:
				getSites().clear();
				return;
			case OutlookPackage.SITE_DIRECTORY__CONNECTION:
				setConnection(CONNECTION_EDEFAULT);
				return;
			case OutlookPackage.SITE_DIRECTORY__STATION_NAME:
				setStationName(STATION_NAME_EDEFAULT);
				return;
			case OutlookPackage.SITE_DIRECTORY__STATION_SITE_ID:
				setStationSiteId(STATION_SITE_ID_EDEFAULT);
				return;
			case OutlookPackage.SITE_DIRECTORY__STATION_CHOSEN:
				setStationChosen(STATION_CHOSEN_EDEFAULT);
				return;
			case OutlookPackage.SITE_DIRECTORY__STATION_ACTIVITY:
				setStationActivity(STATION_ACTIVITY_EDEFAULT);
				return;
			case OutlookPackage.SITE_DIRECTORY__STATION_LAST_SEEN:
				setStationLastSeen(STATION_LAST_SEEN_EDEFAULT);
				return;
		}
		super.eUnset(featureID);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public boolean eIsSet(int featureID) {
		switch (featureID) {
			case OutlookPackage.SITE_DIRECTORY__SITES:
				return sites != null && !sites.isEmpty();
			case OutlookPackage.SITE_DIRECTORY__CONNECTION:
				return CONNECTION_EDEFAULT == null ? connection != null : !CONNECTION_EDEFAULT.equals(connection);
			case OutlookPackage.SITE_DIRECTORY__STATION_NAME:
				return STATION_NAME_EDEFAULT == null ? stationName != null : !STATION_NAME_EDEFAULT.equals(stationName);
			case OutlookPackage.SITE_DIRECTORY__STATION_SITE_ID:
				return STATION_SITE_ID_EDEFAULT == null ? stationSiteId != null : !STATION_SITE_ID_EDEFAULT.equals(stationSiteId);
			case OutlookPackage.SITE_DIRECTORY__STATION_CHOSEN:
				return stationChosen != STATION_CHOSEN_EDEFAULT;
			case OutlookPackage.SITE_DIRECTORY__STATION_ACTIVITY:
				return STATION_ACTIVITY_EDEFAULT == null ? stationActivity != null : !STATION_ACTIVITY_EDEFAULT.equals(stationActivity);
			case OutlookPackage.SITE_DIRECTORY__STATION_LAST_SEEN:
				return STATION_LAST_SEEN_EDEFAULT == null ? stationLastSeen != null : !STATION_LAST_SEEN_EDEFAULT.equals(stationLastSeen);
		}
		return super.eIsSet(featureID);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public String toString() {
		if (eIsProxy()) return super.toString();

		StringBuilder result = new StringBuilder(super.toString());
		result.append(" (connection: ");
		result.append(connection);
		result.append(", stationName: ");
		result.append(stationName);
		result.append(", stationSiteId: ");
		result.append(stationSiteId);
		result.append(", stationChosen: ");
		result.append(stationChosen);
		result.append(", stationActivity: ");
		result.append(stationActivity);
		result.append(", stationLastSeen: ");
		result.append(stationLastSeen);
		result.append(')');
		return result.toString();
	}

} //SiteDirectoryImpl
