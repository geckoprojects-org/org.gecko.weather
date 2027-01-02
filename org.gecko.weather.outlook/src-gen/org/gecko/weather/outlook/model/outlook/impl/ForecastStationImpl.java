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

import org.gecko.weather.outlook.model.outlook.ForecastPoint;
import org.gecko.weather.outlook.model.outlook.ForecastStation;
import org.gecko.weather.outlook.model.outlook.OutlookPackage;

/**
 * <!-- begin-user-doc -->
 * An implementation of the model object '<em><b>Forecast Station</b></em>'.
 * <!-- end-user-doc -->
 * <p>
 * The following features are implemented:
 * </p>
 * <ul>
 *   <li>{@link org.gecko.weather.outlook.model.outlook.impl.ForecastStationImpl#getProviderId <em>Provider Id</em>}</li>
 *   <li>{@link org.gecko.weather.outlook.model.outlook.impl.ForecastStationImpl#getProductId <em>Product Id</em>}</li>
 *   <li>{@link org.gecko.weather.outlook.model.outlook.impl.ForecastStationImpl#getStationId <em>Station Id</em>}</li>
 *   <li>{@link org.gecko.weather.outlook.model.outlook.impl.ForecastStationImpl#getName <em>Name</em>}</li>
 *   <li>{@link org.gecko.weather.outlook.model.outlook.impl.ForecastStationImpl#getDistanceMeters <em>Distance Meters</em>}</li>
 *   <li>{@link org.gecko.weather.outlook.model.outlook.impl.ForecastStationImpl#getIssuedAt <em>Issued At</em>}</li>
 *   <li>{@link org.gecko.weather.outlook.model.outlook.impl.ForecastStationImpl#getFetchedAt <em>Fetched At</em>}</li>
 *   <li>{@link org.gecko.weather.outlook.model.outlook.impl.ForecastStationImpl#isCompared <em>Compared</em>}</li>
 *   <li>{@link org.gecko.weather.outlook.model.outlook.impl.ForecastStationImpl#getPoints <em>Points</em>}</li>
 * </ul>
 *
 * @generated
 */
public class ForecastStationImpl extends MinimalEObjectImpl.Container implements ForecastStation {
	/**
	 * The default value of the '{@link #getProviderId() <em>Provider Id</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getProviderId()
	 * @generated
	 * @ordered
	 */
	protected static final String PROVIDER_ID_EDEFAULT = null;

	/**
	 * The cached value of the '{@link #getProviderId() <em>Provider Id</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getProviderId()
	 * @generated
	 * @ordered
	 */
	protected String providerId = PROVIDER_ID_EDEFAULT;

	/**
	 * The default value of the '{@link #getProductId() <em>Product Id</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getProductId()
	 * @generated
	 * @ordered
	 */
	protected static final String PRODUCT_ID_EDEFAULT = null;

	/**
	 * The cached value of the '{@link #getProductId() <em>Product Id</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getProductId()
	 * @generated
	 * @ordered
	 */
	protected String productId = PRODUCT_ID_EDEFAULT;

	/**
	 * The default value of the '{@link #getStationId() <em>Station Id</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getStationId()
	 * @generated
	 * @ordered
	 */
	protected static final String STATION_ID_EDEFAULT = null;

	/**
	 * The cached value of the '{@link #getStationId() <em>Station Id</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getStationId()
	 * @generated
	 * @ordered
	 */
	protected String stationId = STATION_ID_EDEFAULT;

	/**
	 * The default value of the '{@link #getName() <em>Name</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getName()
	 * @generated
	 * @ordered
	 */
	protected static final String NAME_EDEFAULT = null;

	/**
	 * The cached value of the '{@link #getName() <em>Name</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getName()
	 * @generated
	 * @ordered
	 */
	protected String name = NAME_EDEFAULT;

	/**
	 * The default value of the '{@link #getDistanceMeters() <em>Distance Meters</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getDistanceMeters()
	 * @generated
	 * @ordered
	 */
	protected static final double DISTANCE_METERS_EDEFAULT = 0.0;

	/**
	 * The cached value of the '{@link #getDistanceMeters() <em>Distance Meters</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getDistanceMeters()
	 * @generated
	 * @ordered
	 */
	protected double distanceMeters = DISTANCE_METERS_EDEFAULT;

	/**
	 * This is true if the Distance Meters attribute has been set.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 * @ordered
	 */
	protected boolean distanceMetersESet;

	/**
	 * The default value of the '{@link #getIssuedAt() <em>Issued At</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getIssuedAt()
	 * @generated
	 * @ordered
	 */
	protected static final Date ISSUED_AT_EDEFAULT = null;

	/**
	 * The cached value of the '{@link #getIssuedAt() <em>Issued At</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getIssuedAt()
	 * @generated
	 * @ordered
	 */
	protected Date issuedAt = ISSUED_AT_EDEFAULT;

	/**
	 * The default value of the '{@link #getFetchedAt() <em>Fetched At</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getFetchedAt()
	 * @generated
	 * @ordered
	 */
	protected static final Date FETCHED_AT_EDEFAULT = null;

	/**
	 * The cached value of the '{@link #getFetchedAt() <em>Fetched At</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getFetchedAt()
	 * @generated
	 * @ordered
	 */
	protected Date fetchedAt = FETCHED_AT_EDEFAULT;

	/**
	 * The default value of the '{@link #isCompared() <em>Compared</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #isCompared()
	 * @generated
	 * @ordered
	 */
	protected static final boolean COMPARED_EDEFAULT = false;

	/**
	 * The cached value of the '{@link #isCompared() <em>Compared</em>}' attribute.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #isCompared()
	 * @generated
	 * @ordered
	 */
	protected boolean compared = COMPARED_EDEFAULT;

	/**
	 * The cached value of the '{@link #getPoints() <em>Points</em>}' containment reference list.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #getPoints()
	 * @generated
	 * @ordered
	 */
	protected EList<ForecastPoint> points;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	protected ForecastStationImpl() {
		super();
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	protected EClass eStaticClass() {
		return OutlookPackage.Literals.FORECAST_STATION;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public String getProviderId() {
		return providerId;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setProviderId(String newProviderId) {
		String oldProviderId = providerId;
		providerId = newProviderId;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, OutlookPackage.FORECAST_STATION__PROVIDER_ID, oldProviderId, providerId));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public String getProductId() {
		return productId;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setProductId(String newProductId) {
		String oldProductId = productId;
		productId = newProductId;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, OutlookPackage.FORECAST_STATION__PRODUCT_ID, oldProductId, productId));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public String getStationId() {
		return stationId;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setStationId(String newStationId) {
		String oldStationId = stationId;
		stationId = newStationId;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, OutlookPackage.FORECAST_STATION__STATION_ID, oldStationId, stationId));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public String getName() {
		return name;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setName(String newName) {
		String oldName = name;
		name = newName;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, OutlookPackage.FORECAST_STATION__NAME, oldName, name));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public double getDistanceMeters() {
		return distanceMeters;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setDistanceMeters(double newDistanceMeters) {
		double oldDistanceMeters = distanceMeters;
		distanceMeters = newDistanceMeters;
		boolean oldDistanceMetersESet = distanceMetersESet;
		distanceMetersESet = true;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, OutlookPackage.FORECAST_STATION__DISTANCE_METERS, oldDistanceMeters, distanceMeters, !oldDistanceMetersESet));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void unsetDistanceMeters() {
		double oldDistanceMeters = distanceMeters;
		boolean oldDistanceMetersESet = distanceMetersESet;
		distanceMeters = DISTANCE_METERS_EDEFAULT;
		distanceMetersESet = false;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.UNSET, OutlookPackage.FORECAST_STATION__DISTANCE_METERS, oldDistanceMeters, DISTANCE_METERS_EDEFAULT, oldDistanceMetersESet));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public boolean isSetDistanceMeters() {
		return distanceMetersESet;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public Date getIssuedAt() {
		return issuedAt;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setIssuedAt(Date newIssuedAt) {
		Date oldIssuedAt = issuedAt;
		issuedAt = newIssuedAt;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, OutlookPackage.FORECAST_STATION__ISSUED_AT, oldIssuedAt, issuedAt));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public Date getFetchedAt() {
		return fetchedAt;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setFetchedAt(Date newFetchedAt) {
		Date oldFetchedAt = fetchedAt;
		fetchedAt = newFetchedAt;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, OutlookPackage.FORECAST_STATION__FETCHED_AT, oldFetchedAt, fetchedAt));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public boolean isCompared() {
		return compared;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public void setCompared(boolean newCompared) {
		boolean oldCompared = compared;
		compared = newCompared;
		if (eNotificationRequired())
			eNotify(new ENotificationImpl(this, Notification.SET, OutlookPackage.FORECAST_STATION__COMPARED, oldCompared, compared));
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EList<ForecastPoint> getPoints() {
		if (points == null) {
			points = new EObjectContainmentEList<ForecastPoint>(ForecastPoint.class, this, OutlookPackage.FORECAST_STATION__POINTS);
		}
		return points;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public NotificationChain eInverseRemove(InternalEObject otherEnd, int featureID, NotificationChain msgs) {
		switch (featureID) {
			case OutlookPackage.FORECAST_STATION__POINTS:
				return ((InternalEList<?>)getPoints()).basicRemove(otherEnd, msgs);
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
			case OutlookPackage.FORECAST_STATION__PROVIDER_ID:
				return getProviderId();
			case OutlookPackage.FORECAST_STATION__PRODUCT_ID:
				return getProductId();
			case OutlookPackage.FORECAST_STATION__STATION_ID:
				return getStationId();
			case OutlookPackage.FORECAST_STATION__NAME:
				return getName();
			case OutlookPackage.FORECAST_STATION__DISTANCE_METERS:
				return getDistanceMeters();
			case OutlookPackage.FORECAST_STATION__ISSUED_AT:
				return getIssuedAt();
			case OutlookPackage.FORECAST_STATION__FETCHED_AT:
				return getFetchedAt();
			case OutlookPackage.FORECAST_STATION__COMPARED:
				return isCompared();
			case OutlookPackage.FORECAST_STATION__POINTS:
				return getPoints();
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
			case OutlookPackage.FORECAST_STATION__PROVIDER_ID:
				setProviderId((String)newValue);
				return;
			case OutlookPackage.FORECAST_STATION__PRODUCT_ID:
				setProductId((String)newValue);
				return;
			case OutlookPackage.FORECAST_STATION__STATION_ID:
				setStationId((String)newValue);
				return;
			case OutlookPackage.FORECAST_STATION__NAME:
				setName((String)newValue);
				return;
			case OutlookPackage.FORECAST_STATION__DISTANCE_METERS:
				setDistanceMeters((Double)newValue);
				return;
			case OutlookPackage.FORECAST_STATION__ISSUED_AT:
				setIssuedAt((Date)newValue);
				return;
			case OutlookPackage.FORECAST_STATION__FETCHED_AT:
				setFetchedAt((Date)newValue);
				return;
			case OutlookPackage.FORECAST_STATION__COMPARED:
				setCompared((Boolean)newValue);
				return;
			case OutlookPackage.FORECAST_STATION__POINTS:
				getPoints().clear();
				getPoints().addAll((Collection<? extends ForecastPoint>)newValue);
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
			case OutlookPackage.FORECAST_STATION__PROVIDER_ID:
				setProviderId(PROVIDER_ID_EDEFAULT);
				return;
			case OutlookPackage.FORECAST_STATION__PRODUCT_ID:
				setProductId(PRODUCT_ID_EDEFAULT);
				return;
			case OutlookPackage.FORECAST_STATION__STATION_ID:
				setStationId(STATION_ID_EDEFAULT);
				return;
			case OutlookPackage.FORECAST_STATION__NAME:
				setName(NAME_EDEFAULT);
				return;
			case OutlookPackage.FORECAST_STATION__DISTANCE_METERS:
				unsetDistanceMeters();
				return;
			case OutlookPackage.FORECAST_STATION__ISSUED_AT:
				setIssuedAt(ISSUED_AT_EDEFAULT);
				return;
			case OutlookPackage.FORECAST_STATION__FETCHED_AT:
				setFetchedAt(FETCHED_AT_EDEFAULT);
				return;
			case OutlookPackage.FORECAST_STATION__COMPARED:
				setCompared(COMPARED_EDEFAULT);
				return;
			case OutlookPackage.FORECAST_STATION__POINTS:
				getPoints().clear();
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
			case OutlookPackage.FORECAST_STATION__PROVIDER_ID:
				return PROVIDER_ID_EDEFAULT == null ? providerId != null : !PROVIDER_ID_EDEFAULT.equals(providerId);
			case OutlookPackage.FORECAST_STATION__PRODUCT_ID:
				return PRODUCT_ID_EDEFAULT == null ? productId != null : !PRODUCT_ID_EDEFAULT.equals(productId);
			case OutlookPackage.FORECAST_STATION__STATION_ID:
				return STATION_ID_EDEFAULT == null ? stationId != null : !STATION_ID_EDEFAULT.equals(stationId);
			case OutlookPackage.FORECAST_STATION__NAME:
				return NAME_EDEFAULT == null ? name != null : !NAME_EDEFAULT.equals(name);
			case OutlookPackage.FORECAST_STATION__DISTANCE_METERS:
				return isSetDistanceMeters();
			case OutlookPackage.FORECAST_STATION__ISSUED_AT:
				return ISSUED_AT_EDEFAULT == null ? issuedAt != null : !ISSUED_AT_EDEFAULT.equals(issuedAt);
			case OutlookPackage.FORECAST_STATION__FETCHED_AT:
				return FETCHED_AT_EDEFAULT == null ? fetchedAt != null : !FETCHED_AT_EDEFAULT.equals(fetchedAt);
			case OutlookPackage.FORECAST_STATION__COMPARED:
				return compared != COMPARED_EDEFAULT;
			case OutlookPackage.FORECAST_STATION__POINTS:
				return points != null && !points.isEmpty();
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
		result.append(" (providerId: ");
		result.append(providerId);
		result.append(", productId: ");
		result.append(productId);
		result.append(", stationId: ");
		result.append(stationId);
		result.append(", name: ");
		result.append(name);
		result.append(", distanceMeters: ");
		if (distanceMetersESet) result.append(distanceMeters); else result.append("<unset>");
		result.append(", issuedAt: ");
		result.append(issuedAt);
		result.append(", fetchedAt: ");
		result.append(fetchedAt);
		result.append(", compared: ");
		result.append(compared);
		result.append(')');
		return result.toString();
	}

} //ForecastStationImpl
