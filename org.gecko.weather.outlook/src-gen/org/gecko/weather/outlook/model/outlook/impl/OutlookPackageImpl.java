/**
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

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EReference;

import org.eclipse.emf.ecore.impl.EPackageImpl;

import org.gecko.weather.outlook.model.outlook.Access;
import org.gecko.weather.outlook.model.outlook.DayOutlook;
import org.gecko.weather.outlook.model.outlook.ForecastPoint;
import org.gecko.weather.outlook.model.outlook.ForecastStation;
import org.gecko.weather.outlook.model.outlook.HourOutlook;
import org.gecko.weather.outlook.model.outlook.MeasuredPoint;
import org.gecko.weather.outlook.model.outlook.Observation;
import org.gecko.weather.outlook.model.outlook.Outlook;
import org.gecko.weather.outlook.model.outlook.OutlookFactory;
import org.gecko.weather.outlook.model.outlook.OutlookPackage;
import org.gecko.weather.outlook.model.outlook.SiteDirectory;
import org.gecko.weather.outlook.model.outlook.SiteEntry;
import org.gecko.weather.outlook.model.outlook.SourceNote;

/**
 * <!-- begin-user-doc -->
 * An implementation of the model <b>Package</b>.
 * <!-- end-user-doc -->
 * @generated
 */
public class OutlookPackageImpl extends EPackageImpl implements OutlookPackage {
	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass siteDirectoryEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass siteEntryEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass outlookEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass forecastStationEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass forecastPointEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass measuredPointEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass observationEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass hourOutlookEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass dayOutlookEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass sourceNoteEClass = null;

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private EClass accessEClass = null;

	/**
	 * Creates an instance of the model <b>Package</b>, registered with
	 * {@link org.eclipse.emf.ecore.EPackage.Registry EPackage.Registry} by the package
	 * package URI value.
	 * <p>Note: the correct way to create the package is via the static
	 * factory method {@link #init init()}, which also performs
	 * initialization of the package, or returns the registered package,
	 * if one already exists.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see org.eclipse.emf.ecore.EPackage.Registry
	 * @see org.gecko.weather.outlook.model.outlook.OutlookPackage#eNS_URI
	 * @see #init()
	 * @generated
	 */
	private OutlookPackageImpl() {
		super(eNS_URI, OutlookFactory.eINSTANCE);
	}
	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private static boolean isInited = false;

	/**
	 * Creates, registers, and initializes the <b>Package</b> for this model, and for any others upon which it depends.
	 *
	 * <p>This method is used to initialize {@link OutlookPackage#eINSTANCE} when that field is accessed.
	 * Clients should not invoke it directly. Instead, they should simply access that field to obtain the package.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @see #eNS_URI
	 * @see #createPackageContents()
	 * @see #initializePackageContents()
	 * @generated
	 */
	public static OutlookPackage init() {
		if (isInited) return (OutlookPackage)EPackage.Registry.INSTANCE.getEPackage(OutlookPackage.eNS_URI);

		// Obtain or create and register package
		Object registeredOutlookPackage = EPackage.Registry.INSTANCE.get(eNS_URI);
		OutlookPackageImpl theOutlookPackage = registeredOutlookPackage instanceof OutlookPackageImpl ? (OutlookPackageImpl)registeredOutlookPackage : new OutlookPackageImpl();

		isInited = true;

		// Create package meta-data objects
		theOutlookPackage.createPackageContents();

		// Initialize created meta-data
		theOutlookPackage.initializePackageContents();

		// Mark meta-data to indicate it can't be changed
		theOutlookPackage.freeze();

		// Update the registry and return the package
		EPackage.Registry.INSTANCE.put(OutlookPackage.eNS_URI, theOutlookPackage);
		return theOutlookPackage;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getSiteDirectory() {
		return siteDirectoryEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getSiteDirectory_Sites() {
		return (EReference)siteDirectoryEClass.getEStructuralFeatures().get(0);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getSiteDirectory_Connection() {
		return (EAttribute)siteDirectoryEClass.getEStructuralFeatures().get(1);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getSiteDirectory_StationName() {
		return (EAttribute)siteDirectoryEClass.getEStructuralFeatures().get(2);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getSiteDirectory_StationSiteId() {
		return (EAttribute)siteDirectoryEClass.getEStructuralFeatures().get(3);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getSiteDirectory_StationChosen() {
		return (EAttribute)siteDirectoryEClass.getEStructuralFeatures().get(4);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getSiteDirectory_StationActivity() {
		return (EAttribute)siteDirectoryEClass.getEStructuralFeatures().get(5);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getSiteDirectory_StationLastSeen() {
		return (EAttribute)siteDirectoryEClass.getEStructuralFeatures().get(6);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getSiteEntry() {
		return siteEntryEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getSiteEntry_Id() {
		return (EAttribute)siteEntryEClass.getEStructuralFeatures().get(0);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getSiteEntry_Name() {
		return (EAttribute)siteEntryEClass.getEStructuralFeatures().get(1);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getSiteEntry_Latitude() {
		return (EAttribute)siteEntryEClass.getEStructuralFeatures().get(2);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getSiteEntry_Longitude() {
		return (EAttribute)siteEntryEClass.getEStructuralFeatures().get(3);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getSiteEntry_TimeZone() {
		return (EAttribute)siteEntryEClass.getEStructuralFeatures().get(4);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getSiteEntry_Connection() {
		return (EAttribute)siteEntryEClass.getEStructuralFeatures().get(5);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getSiteEntry_OwnConnection() {
		return (EAttribute)siteEntryEClass.getEStructuralFeatures().get(6);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getSiteEntry_LastContact() {
		return (EAttribute)siteEntryEClass.getEStructuralFeatures().get(7);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getSiteEntry_KeptUntil() {
		return (EAttribute)siteEntryEClass.getEStructuralFeatures().get(8);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getOutlook() {
		return outlookEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getOutlook_SiteId() {
		return (EAttribute)outlookEClass.getEStructuralFeatures().get(0);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getOutlook_SiteName() {
		return (EAttribute)outlookEClass.getEStructuralFeatures().get(1);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getOutlook_Latitude() {
		return (EAttribute)outlookEClass.getEStructuralFeatures().get(2);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getOutlook_Longitude() {
		return (EAttribute)outlookEClass.getEStructuralFeatures().get(3);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getOutlook_TimeZone() {
		return (EAttribute)outlookEClass.getEStructuralFeatures().get(4);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getOutlook_GeneratedAt() {
		return (EAttribute)outlookEClass.getEStructuralFeatures().get(5);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getOutlook_FetchedAt() {
		return (EAttribute)outlookEClass.getEStructuralFeatures().get(6);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getOutlook_Hours() {
		return (EReference)outlookEClass.getEStructuralFeatures().get(7);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getOutlook_Today() {
		return (EReference)outlookEClass.getEStructuralFeatures().get(8);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getOutlook_Days() {
		return (EReference)outlookEClass.getEStructuralFeatures().get(9);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getOutlook_Sources() {
		return (EReference)outlookEClass.getEStructuralFeatures().get(10);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getOutlook_Measured() {
		return (EReference)outlookEClass.getEStructuralFeatures().get(11);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getOutlook_Stations() {
		return (EReference)outlookEClass.getEStructuralFeatures().get(12);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getOutlook_Observation() {
		return (EReference)outlookEClass.getEStructuralFeatures().get(13);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getForecastStation() {
		return forecastStationEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getForecastStation_ProviderId() {
		return (EAttribute)forecastStationEClass.getEStructuralFeatures().get(0);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getForecastStation_ProductId() {
		return (EAttribute)forecastStationEClass.getEStructuralFeatures().get(1);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getForecastStation_StationId() {
		return (EAttribute)forecastStationEClass.getEStructuralFeatures().get(2);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getForecastStation_Name() {
		return (EAttribute)forecastStationEClass.getEStructuralFeatures().get(3);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getForecastStation_DistanceMeters() {
		return (EAttribute)forecastStationEClass.getEStructuralFeatures().get(4);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getForecastStation_IssuedAt() {
		return (EAttribute)forecastStationEClass.getEStructuralFeatures().get(5);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getForecastStation_FetchedAt() {
		return (EAttribute)forecastStationEClass.getEStructuralFeatures().get(6);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getForecastStation_Compared() {
		return (EAttribute)forecastStationEClass.getEStructuralFeatures().get(7);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EReference getForecastStation_Points() {
		return (EReference)forecastStationEClass.getEStructuralFeatures().get(8);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getForecastPoint() {
		return forecastPointEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getForecastPoint_Time() {
		return (EAttribute)forecastPointEClass.getEStructuralFeatures().get(0);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getForecastPoint_Temperature() {
		return (EAttribute)forecastPointEClass.getEStructuralFeatures().get(1);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getForecastPoint_GlobalRadiation() {
		return (EAttribute)forecastPointEClass.getEStructuralFeatures().get(2);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getMeasuredPoint() {
		return measuredPointEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getMeasuredPoint_Time() {
		return (EAttribute)measuredPointEClass.getEStructuralFeatures().get(0);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getMeasuredPoint_Temperature() {
		return (EAttribute)measuredPointEClass.getEStructuralFeatures().get(1);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getMeasuredPoint_Humidity() {
		return (EAttribute)measuredPointEClass.getEStructuralFeatures().get(2);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getMeasuredPoint_WindSpeed() {
		return (EAttribute)measuredPointEClass.getEStructuralFeatures().get(3);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getMeasuredPoint_WindGust() {
		return (EAttribute)measuredPointEClass.getEStructuralFeatures().get(4);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getMeasuredPoint_WindDirection() {
		return (EAttribute)measuredPointEClass.getEStructuralFeatures().get(5);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getMeasuredPoint_GlobalRadiation() {
		return (EAttribute)measuredPointEClass.getEStructuralFeatures().get(6);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getObservation() {
		return observationEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getObservation_Time() {
		return (EAttribute)observationEClass.getEStructuralFeatures().get(0);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getObservation_ProviderId() {
		return (EAttribute)observationEClass.getEStructuralFeatures().get(1);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getObservation_ProductId() {
		return (EAttribute)observationEClass.getEStructuralFeatures().get(2);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getObservation_StationId() {
		return (EAttribute)observationEClass.getEStructuralFeatures().get(3);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getObservation_Temperature() {
		return (EAttribute)observationEClass.getEStructuralFeatures().get(4);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getObservation_Humidity() {
		return (EAttribute)observationEClass.getEStructuralFeatures().get(5);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getObservation_WindSpeed() {
		return (EAttribute)observationEClass.getEStructuralFeatures().get(6);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getObservation_WindGust() {
		return (EAttribute)observationEClass.getEStructuralFeatures().get(7);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getObservation_WindDirection() {
		return (EAttribute)observationEClass.getEStructuralFeatures().get(8);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getObservation_GlobalRadiation() {
		return (EAttribute)observationEClass.getEStructuralFeatures().get(9);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getObservation_UvIndex() {
		return (EAttribute)observationEClass.getEStructuralFeatures().get(10);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getObservation_RainTotal() {
		return (EAttribute)observationEClass.getEStructuralFeatures().get(11);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getObservation_BatteryLevel() {
		return (EAttribute)observationEClass.getEStructuralFeatures().get(12);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getObservation_CapacitorVoltage() {
		return (EAttribute)observationEClass.getEStructuralFeatures().get(13);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getObservation_SignalStrength() {
		return (EAttribute)observationEClass.getEStructuralFeatures().get(14);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getHourOutlook() {
		return hourOutlookEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getHourOutlook_Time() {
		return (EAttribute)hourOutlookEClass.getEStructuralFeatures().get(0);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getHourOutlook_Temperature() {
		return (EAttribute)hourOutlookEClass.getEStructuralFeatures().get(1);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getHourOutlook_DewPoint() {
		return (EAttribute)hourOutlookEClass.getEStructuralFeatures().get(2);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getHourOutlook_CloudCover() {
		return (EAttribute)hourOutlookEClass.getEStructuralFeatures().get(3);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getHourOutlook_Precipitation() {
		return (EAttribute)hourOutlookEClass.getEStructuralFeatures().get(4);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getHourOutlook_PrecipitationProbability() {
		return (EAttribute)hourOutlookEClass.getEStructuralFeatures().get(5);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getHourOutlook_WindSpeed() {
		return (EAttribute)hourOutlookEClass.getEStructuralFeatures().get(6);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getHourOutlook_WindGust() {
		return (EAttribute)hourOutlookEClass.getEStructuralFeatures().get(7);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getHourOutlook_WindDirection() {
		return (EAttribute)hourOutlookEClass.getEStructuralFeatures().get(8);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getHourOutlook_GlobalRadiation() {
		return (EAttribute)hourOutlookEClass.getEStructuralFeatures().get(9);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getHourOutlook_DirectRadiation() {
		return (EAttribute)hourOutlookEClass.getEStructuralFeatures().get(10);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getHourOutlook_DiffuseRadiation() {
		return (EAttribute)hourOutlookEClass.getEStructuralFeatures().get(11);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getHourOutlook_SunElevation() {
		return (EAttribute)hourOutlookEClass.getEStructuralFeatures().get(12);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getHourOutlook_SunAzimuth() {
		return (EAttribute)hourOutlookEClass.getEStructuralFeatures().get(13);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getHourOutlook_WeatherCode() {
		return (EAttribute)hourOutlookEClass.getEStructuralFeatures().get(14);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getHourOutlook_Daylight() {
		return (EAttribute)hourOutlookEClass.getEStructuralFeatures().get(15);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getDayOutlook() {
		return dayOutlookEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getDayOutlook_Date() {
		return (EAttribute)dayOutlookEClass.getEStructuralFeatures().get(0);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getDayOutlook_TemperatureMin() {
		return (EAttribute)dayOutlookEClass.getEStructuralFeatures().get(1);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getDayOutlook_TemperatureMax() {
		return (EAttribute)dayOutlookEClass.getEStructuralFeatures().get(2);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getDayOutlook_Precipitation() {
		return (EAttribute)dayOutlookEClass.getEStructuralFeatures().get(3);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getDayOutlook_PrecipitationProbability() {
		return (EAttribute)dayOutlookEClass.getEStructuralFeatures().get(4);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getDayOutlook_SunshineHours() {
		return (EAttribute)dayOutlookEClass.getEStructuralFeatures().get(5);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getDayOutlook_Insolation() {
		return (EAttribute)dayOutlookEClass.getEStructuralFeatures().get(6);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getDayOutlook_CloudCoverMean() {
		return (EAttribute)dayOutlookEClass.getEStructuralFeatures().get(7);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getDayOutlook_WindGustMax() {
		return (EAttribute)dayOutlookEClass.getEStructuralFeatures().get(8);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getDayOutlook_UvIndexMax() {
		return (EAttribute)dayOutlookEClass.getEStructuralFeatures().get(9);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getDayOutlook_WeatherCode() {
		return (EAttribute)dayOutlookEClass.getEStructuralFeatures().get(10);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getDayOutlook_Sunrise() {
		return (EAttribute)dayOutlookEClass.getEStructuralFeatures().get(11);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getDayOutlook_Sunset() {
		return (EAttribute)dayOutlookEClass.getEStructuralFeatures().get(12);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getDayOutlook_SolarNoon() {
		return (EAttribute)dayOutlookEClass.getEStructuralFeatures().get(13);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getDayOutlook_DaylightHours() {
		return (EAttribute)dayOutlookEClass.getEStructuralFeatures().get(14);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getSourceNote() {
		return sourceNoteEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getSourceNote_Quantities() {
		return (EAttribute)sourceNoteEClass.getEStructuralFeatures().get(0);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getSourceNote_ProviderId() {
		return (EAttribute)sourceNoteEClass.getEStructuralFeatures().get(1);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getSourceNote_ProductId() {
		return (EAttribute)sourceNoteEClass.getEStructuralFeatures().get(2);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getSourceNote_Location() {
		return (EAttribute)sourceNoteEClass.getEStructuralFeatures().get(3);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getSourceNote_StationId() {
		return (EAttribute)sourceNoteEClass.getEStructuralFeatures().get(4);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getSourceNote_DistanceMeters() {
		return (EAttribute)sourceNoteEClass.getEStructuralFeatures().get(5);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getSourceNote_IssuedAt() {
		return (EAttribute)sourceNoteEClass.getEStructuralFeatures().get(6);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EClass getAccess() {
		return accessEClass;
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getAccess_ClientId() {
		return (EAttribute)accessEClass.getEStructuralFeatures().get(0);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getAccess_Secret() {
		return (EAttribute)accessEClass.getEStructuralFeatures().get(1);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getAccess_Connection() {
		return (EAttribute)accessEClass.getEStructuralFeatures().get(2);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getAccess_LastContact() {
		return (EAttribute)accessEClass.getEStructuralFeatures().get(3);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public EAttribute getAccess_KeptUntil() {
		return (EAttribute)accessEClass.getEStructuralFeatures().get(4);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	@Override
	public OutlookFactory getOutlookFactory() {
		return (OutlookFactory)getEFactoryInstance();
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private boolean isCreated = false;

	/**
	 * Creates the meta-model objects for the package.  This method is
	 * guarded to have no affect on any invocation but its first.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	public void createPackageContents() {
		if (isCreated) return;
		isCreated = true;

		// Create classes and their features
		siteDirectoryEClass = createEClass(SITE_DIRECTORY);
		createEReference(siteDirectoryEClass, SITE_DIRECTORY__SITES);
		createEAttribute(siteDirectoryEClass, SITE_DIRECTORY__CONNECTION);
		createEAttribute(siteDirectoryEClass, SITE_DIRECTORY__STATION_NAME);
		createEAttribute(siteDirectoryEClass, SITE_DIRECTORY__STATION_SITE_ID);
		createEAttribute(siteDirectoryEClass, SITE_DIRECTORY__STATION_CHOSEN);
		createEAttribute(siteDirectoryEClass, SITE_DIRECTORY__STATION_ACTIVITY);
		createEAttribute(siteDirectoryEClass, SITE_DIRECTORY__STATION_LAST_SEEN);

		siteEntryEClass = createEClass(SITE_ENTRY);
		createEAttribute(siteEntryEClass, SITE_ENTRY__ID);
		createEAttribute(siteEntryEClass, SITE_ENTRY__NAME);
		createEAttribute(siteEntryEClass, SITE_ENTRY__LATITUDE);
		createEAttribute(siteEntryEClass, SITE_ENTRY__LONGITUDE);
		createEAttribute(siteEntryEClass, SITE_ENTRY__TIME_ZONE);
		createEAttribute(siteEntryEClass, SITE_ENTRY__CONNECTION);
		createEAttribute(siteEntryEClass, SITE_ENTRY__OWN_CONNECTION);
		createEAttribute(siteEntryEClass, SITE_ENTRY__LAST_CONTACT);
		createEAttribute(siteEntryEClass, SITE_ENTRY__KEPT_UNTIL);

		outlookEClass = createEClass(OUTLOOK);
		createEAttribute(outlookEClass, OUTLOOK__SITE_ID);
		createEAttribute(outlookEClass, OUTLOOK__SITE_NAME);
		createEAttribute(outlookEClass, OUTLOOK__LATITUDE);
		createEAttribute(outlookEClass, OUTLOOK__LONGITUDE);
		createEAttribute(outlookEClass, OUTLOOK__TIME_ZONE);
		createEAttribute(outlookEClass, OUTLOOK__GENERATED_AT);
		createEAttribute(outlookEClass, OUTLOOK__FETCHED_AT);
		createEReference(outlookEClass, OUTLOOK__HOURS);
		createEReference(outlookEClass, OUTLOOK__TODAY);
		createEReference(outlookEClass, OUTLOOK__DAYS);
		createEReference(outlookEClass, OUTLOOK__SOURCES);
		createEReference(outlookEClass, OUTLOOK__MEASURED);
		createEReference(outlookEClass, OUTLOOK__STATIONS);
		createEReference(outlookEClass, OUTLOOK__OBSERVATION);

		forecastStationEClass = createEClass(FORECAST_STATION);
		createEAttribute(forecastStationEClass, FORECAST_STATION__PROVIDER_ID);
		createEAttribute(forecastStationEClass, FORECAST_STATION__PRODUCT_ID);
		createEAttribute(forecastStationEClass, FORECAST_STATION__STATION_ID);
		createEAttribute(forecastStationEClass, FORECAST_STATION__NAME);
		createEAttribute(forecastStationEClass, FORECAST_STATION__DISTANCE_METERS);
		createEAttribute(forecastStationEClass, FORECAST_STATION__ISSUED_AT);
		createEAttribute(forecastStationEClass, FORECAST_STATION__FETCHED_AT);
		createEAttribute(forecastStationEClass, FORECAST_STATION__COMPARED);
		createEReference(forecastStationEClass, FORECAST_STATION__POINTS);

		forecastPointEClass = createEClass(FORECAST_POINT);
		createEAttribute(forecastPointEClass, FORECAST_POINT__TIME);
		createEAttribute(forecastPointEClass, FORECAST_POINT__TEMPERATURE);
		createEAttribute(forecastPointEClass, FORECAST_POINT__GLOBAL_RADIATION);

		measuredPointEClass = createEClass(MEASURED_POINT);
		createEAttribute(measuredPointEClass, MEASURED_POINT__TIME);
		createEAttribute(measuredPointEClass, MEASURED_POINT__TEMPERATURE);
		createEAttribute(measuredPointEClass, MEASURED_POINT__HUMIDITY);
		createEAttribute(measuredPointEClass, MEASURED_POINT__WIND_SPEED);
		createEAttribute(measuredPointEClass, MEASURED_POINT__WIND_GUST);
		createEAttribute(measuredPointEClass, MEASURED_POINT__WIND_DIRECTION);
		createEAttribute(measuredPointEClass, MEASURED_POINT__GLOBAL_RADIATION);

		observationEClass = createEClass(OBSERVATION);
		createEAttribute(observationEClass, OBSERVATION__TIME);
		createEAttribute(observationEClass, OBSERVATION__PROVIDER_ID);
		createEAttribute(observationEClass, OBSERVATION__PRODUCT_ID);
		createEAttribute(observationEClass, OBSERVATION__STATION_ID);
		createEAttribute(observationEClass, OBSERVATION__TEMPERATURE);
		createEAttribute(observationEClass, OBSERVATION__HUMIDITY);
		createEAttribute(observationEClass, OBSERVATION__WIND_SPEED);
		createEAttribute(observationEClass, OBSERVATION__WIND_GUST);
		createEAttribute(observationEClass, OBSERVATION__WIND_DIRECTION);
		createEAttribute(observationEClass, OBSERVATION__GLOBAL_RADIATION);
		createEAttribute(observationEClass, OBSERVATION__UV_INDEX);
		createEAttribute(observationEClass, OBSERVATION__RAIN_TOTAL);
		createEAttribute(observationEClass, OBSERVATION__BATTERY_LEVEL);
		createEAttribute(observationEClass, OBSERVATION__CAPACITOR_VOLTAGE);
		createEAttribute(observationEClass, OBSERVATION__SIGNAL_STRENGTH);

		hourOutlookEClass = createEClass(HOUR_OUTLOOK);
		createEAttribute(hourOutlookEClass, HOUR_OUTLOOK__TIME);
		createEAttribute(hourOutlookEClass, HOUR_OUTLOOK__TEMPERATURE);
		createEAttribute(hourOutlookEClass, HOUR_OUTLOOK__DEW_POINT);
		createEAttribute(hourOutlookEClass, HOUR_OUTLOOK__CLOUD_COVER);
		createEAttribute(hourOutlookEClass, HOUR_OUTLOOK__PRECIPITATION);
		createEAttribute(hourOutlookEClass, HOUR_OUTLOOK__PRECIPITATION_PROBABILITY);
		createEAttribute(hourOutlookEClass, HOUR_OUTLOOK__WIND_SPEED);
		createEAttribute(hourOutlookEClass, HOUR_OUTLOOK__WIND_GUST);
		createEAttribute(hourOutlookEClass, HOUR_OUTLOOK__WIND_DIRECTION);
		createEAttribute(hourOutlookEClass, HOUR_OUTLOOK__GLOBAL_RADIATION);
		createEAttribute(hourOutlookEClass, HOUR_OUTLOOK__DIRECT_RADIATION);
		createEAttribute(hourOutlookEClass, HOUR_OUTLOOK__DIFFUSE_RADIATION);
		createEAttribute(hourOutlookEClass, HOUR_OUTLOOK__SUN_ELEVATION);
		createEAttribute(hourOutlookEClass, HOUR_OUTLOOK__SUN_AZIMUTH);
		createEAttribute(hourOutlookEClass, HOUR_OUTLOOK__WEATHER_CODE);
		createEAttribute(hourOutlookEClass, HOUR_OUTLOOK__DAYLIGHT);

		dayOutlookEClass = createEClass(DAY_OUTLOOK);
		createEAttribute(dayOutlookEClass, DAY_OUTLOOK__DATE);
		createEAttribute(dayOutlookEClass, DAY_OUTLOOK__TEMPERATURE_MIN);
		createEAttribute(dayOutlookEClass, DAY_OUTLOOK__TEMPERATURE_MAX);
		createEAttribute(dayOutlookEClass, DAY_OUTLOOK__PRECIPITATION);
		createEAttribute(dayOutlookEClass, DAY_OUTLOOK__PRECIPITATION_PROBABILITY);
		createEAttribute(dayOutlookEClass, DAY_OUTLOOK__SUNSHINE_HOURS);
		createEAttribute(dayOutlookEClass, DAY_OUTLOOK__INSOLATION);
		createEAttribute(dayOutlookEClass, DAY_OUTLOOK__CLOUD_COVER_MEAN);
		createEAttribute(dayOutlookEClass, DAY_OUTLOOK__WIND_GUST_MAX);
		createEAttribute(dayOutlookEClass, DAY_OUTLOOK__UV_INDEX_MAX);
		createEAttribute(dayOutlookEClass, DAY_OUTLOOK__WEATHER_CODE);
		createEAttribute(dayOutlookEClass, DAY_OUTLOOK__SUNRISE);
		createEAttribute(dayOutlookEClass, DAY_OUTLOOK__SUNSET);
		createEAttribute(dayOutlookEClass, DAY_OUTLOOK__SOLAR_NOON);
		createEAttribute(dayOutlookEClass, DAY_OUTLOOK__DAYLIGHT_HOURS);

		sourceNoteEClass = createEClass(SOURCE_NOTE);
		createEAttribute(sourceNoteEClass, SOURCE_NOTE__QUANTITIES);
		createEAttribute(sourceNoteEClass, SOURCE_NOTE__PROVIDER_ID);
		createEAttribute(sourceNoteEClass, SOURCE_NOTE__PRODUCT_ID);
		createEAttribute(sourceNoteEClass, SOURCE_NOTE__LOCATION);
		createEAttribute(sourceNoteEClass, SOURCE_NOTE__STATION_ID);
		createEAttribute(sourceNoteEClass, SOURCE_NOTE__DISTANCE_METERS);
		createEAttribute(sourceNoteEClass, SOURCE_NOTE__ISSUED_AT);

		accessEClass = createEClass(ACCESS);
		createEAttribute(accessEClass, ACCESS__CLIENT_ID);
		createEAttribute(accessEClass, ACCESS__SECRET);
		createEAttribute(accessEClass, ACCESS__CONNECTION);
		createEAttribute(accessEClass, ACCESS__LAST_CONTACT);
		createEAttribute(accessEClass, ACCESS__KEPT_UNTIL);
	}

	/**
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	private boolean isInitialized = false;

	/**
	 * Complete the initialization of the package and its meta-model.  This
	 * method is guarded to have no affect on any invocation but its first.
	 * <!-- begin-user-doc -->
	 * <!-- end-user-doc -->
	 * @generated
	 */
	public void initializePackageContents() {
		if (isInitialized) return;
		isInitialized = true;

		// Initialize package
		setName(eNAME);
		setNsPrefix(eNS_PREFIX);
		setNsURI(eNS_URI);

		// Create type parameters

		// Set bounds for type parameters

		// Add supertypes to classes

		// Initialize classes, features, and operations; add parameters
		initEClass(siteDirectoryEClass, SiteDirectory.class, "SiteDirectory", !IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);
		initEReference(getSiteDirectory_Sites(), this.getSiteEntry(), null, "sites", null, 0, -1, SiteDirectory.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getSiteDirectory_Connection(), ecorePackage.getEString(), "connection", null, 0, 1, SiteDirectory.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getSiteDirectory_StationName(), ecorePackage.getEString(), "stationName", null, 0, 1, SiteDirectory.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getSiteDirectory_StationSiteId(), ecorePackage.getEString(), "stationSiteId", null, 0, 1, SiteDirectory.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getSiteDirectory_StationChosen(), ecorePackage.getEBoolean(), "stationChosen", null, 0, 1, SiteDirectory.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getSiteDirectory_StationActivity(), ecorePackage.getEString(), "stationActivity", null, 0, 1, SiteDirectory.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getSiteDirectory_StationLastSeen(), ecorePackage.getEDate(), "stationLastSeen", null, 0, 1, SiteDirectory.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);

		initEClass(siteEntryEClass, SiteEntry.class, "SiteEntry", !IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);
		initEAttribute(getSiteEntry_Id(), ecorePackage.getEString(), "id", null, 0, 1, SiteEntry.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getSiteEntry_Name(), ecorePackage.getEString(), "name", null, 0, 1, SiteEntry.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getSiteEntry_Latitude(), ecorePackage.getEDouble(), "latitude", null, 0, 1, SiteEntry.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getSiteEntry_Longitude(), ecorePackage.getEDouble(), "longitude", null, 0, 1, SiteEntry.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getSiteEntry_TimeZone(), ecorePackage.getEString(), "timeZone", null, 0, 1, SiteEntry.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getSiteEntry_Connection(), ecorePackage.getEString(), "connection", null, 0, 1, SiteEntry.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getSiteEntry_OwnConnection(), ecorePackage.getEBoolean(), "ownConnection", null, 0, 1, SiteEntry.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getSiteEntry_LastContact(), ecorePackage.getEDate(), "lastContact", null, 0, 1, SiteEntry.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getSiteEntry_KeptUntil(), ecorePackage.getEDate(), "keptUntil", null, 0, 1, SiteEntry.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);

		initEClass(outlookEClass, Outlook.class, "Outlook", !IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);
		initEAttribute(getOutlook_SiteId(), ecorePackage.getEString(), "siteId", null, 0, 1, Outlook.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getOutlook_SiteName(), ecorePackage.getEString(), "siteName", null, 0, 1, Outlook.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getOutlook_Latitude(), ecorePackage.getEDouble(), "latitude", null, 0, 1, Outlook.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getOutlook_Longitude(), ecorePackage.getEDouble(), "longitude", null, 0, 1, Outlook.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getOutlook_TimeZone(), ecorePackage.getEString(), "timeZone", null, 0, 1, Outlook.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getOutlook_GeneratedAt(), ecorePackage.getEDate(), "generatedAt", null, 0, 1, Outlook.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getOutlook_FetchedAt(), ecorePackage.getEDate(), "fetchedAt", null, 0, 1, Outlook.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getOutlook_Hours(), this.getHourOutlook(), null, "hours", null, 0, -1, Outlook.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getOutlook_Today(), this.getDayOutlook(), null, "today", null, 0, 1, Outlook.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getOutlook_Days(), this.getDayOutlook(), null, "days", null, 0, -1, Outlook.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getOutlook_Sources(), this.getSourceNote(), null, "sources", null, 0, -1, Outlook.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getOutlook_Measured(), this.getMeasuredPoint(), null, "measured", null, 0, -1, Outlook.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getOutlook_Stations(), this.getForecastStation(), null, "stations", null, 0, -1, Outlook.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getOutlook_Observation(), this.getObservation(), null, "observation", null, 0, 1, Outlook.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);

		initEClass(forecastStationEClass, ForecastStation.class, "ForecastStation", !IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);
		initEAttribute(getForecastStation_ProviderId(), ecorePackage.getEString(), "providerId", null, 0, 1, ForecastStation.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getForecastStation_ProductId(), ecorePackage.getEString(), "productId", null, 0, 1, ForecastStation.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getForecastStation_StationId(), ecorePackage.getEString(), "stationId", null, 0, 1, ForecastStation.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getForecastStation_Name(), ecorePackage.getEString(), "name", null, 0, 1, ForecastStation.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getForecastStation_DistanceMeters(), ecorePackage.getEDouble(), "distanceMeters", null, 0, 1, ForecastStation.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getForecastStation_IssuedAt(), ecorePackage.getEDate(), "issuedAt", null, 0, 1, ForecastStation.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getForecastStation_FetchedAt(), ecorePackage.getEDate(), "fetchedAt", null, 0, 1, ForecastStation.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getForecastStation_Compared(), ecorePackage.getEBoolean(), "compared", null, 0, 1, ForecastStation.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEReference(getForecastStation_Points(), this.getForecastPoint(), null, "points", null, 0, -1, ForecastStation.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_COMPOSITE, !IS_RESOLVE_PROXIES, !IS_UNSETTABLE, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);

		initEClass(forecastPointEClass, ForecastPoint.class, "ForecastPoint", !IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);
		initEAttribute(getForecastPoint_Time(), ecorePackage.getEDate(), "time", null, 0, 1, ForecastPoint.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getForecastPoint_Temperature(), ecorePackage.getEDouble(), "temperature", null, 0, 1, ForecastPoint.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getForecastPoint_GlobalRadiation(), ecorePackage.getEDouble(), "globalRadiation", null, 0, 1, ForecastPoint.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);

		initEClass(measuredPointEClass, MeasuredPoint.class, "MeasuredPoint", !IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);
		initEAttribute(getMeasuredPoint_Time(), ecorePackage.getEDate(), "time", null, 0, 1, MeasuredPoint.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getMeasuredPoint_Temperature(), ecorePackage.getEDouble(), "temperature", null, 0, 1, MeasuredPoint.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getMeasuredPoint_Humidity(), ecorePackage.getEDouble(), "humidity", null, 0, 1, MeasuredPoint.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getMeasuredPoint_WindSpeed(), ecorePackage.getEDouble(), "windSpeed", null, 0, 1, MeasuredPoint.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getMeasuredPoint_WindGust(), ecorePackage.getEDouble(), "windGust", null, 0, 1, MeasuredPoint.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getMeasuredPoint_WindDirection(), ecorePackage.getEDouble(), "windDirection", null, 0, 1, MeasuredPoint.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getMeasuredPoint_GlobalRadiation(), ecorePackage.getEDouble(), "globalRadiation", null, 0, 1, MeasuredPoint.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);

		initEClass(observationEClass, Observation.class, "Observation", !IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);
		initEAttribute(getObservation_Time(), ecorePackage.getEDate(), "time", null, 0, 1, Observation.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getObservation_ProviderId(), ecorePackage.getEString(), "providerId", null, 0, 1, Observation.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getObservation_ProductId(), ecorePackage.getEString(), "productId", null, 0, 1, Observation.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getObservation_StationId(), ecorePackage.getEString(), "stationId", null, 0, 1, Observation.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getObservation_Temperature(), ecorePackage.getEDouble(), "temperature", null, 0, 1, Observation.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getObservation_Humidity(), ecorePackage.getEDouble(), "humidity", null, 0, 1, Observation.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getObservation_WindSpeed(), ecorePackage.getEDouble(), "windSpeed", null, 0, 1, Observation.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getObservation_WindGust(), ecorePackage.getEDouble(), "windGust", null, 0, 1, Observation.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getObservation_WindDirection(), ecorePackage.getEDouble(), "windDirection", null, 0, 1, Observation.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getObservation_GlobalRadiation(), ecorePackage.getEDouble(), "globalRadiation", null, 0, 1, Observation.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getObservation_UvIndex(), ecorePackage.getEDouble(), "uvIndex", null, 0, 1, Observation.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getObservation_RainTotal(), ecorePackage.getEDouble(), "rainTotal", null, 0, 1, Observation.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getObservation_BatteryLevel(), ecorePackage.getEDouble(), "batteryLevel", null, 0, 1, Observation.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getObservation_CapacitorVoltage(), ecorePackage.getEDouble(), "capacitorVoltage", null, 0, 1, Observation.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getObservation_SignalStrength(), ecorePackage.getEDouble(), "signalStrength", null, 0, 1, Observation.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);

		initEClass(hourOutlookEClass, HourOutlook.class, "HourOutlook", !IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);
		initEAttribute(getHourOutlook_Time(), ecorePackage.getEDate(), "time", null, 0, 1, HourOutlook.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getHourOutlook_Temperature(), ecorePackage.getEDouble(), "temperature", null, 0, 1, HourOutlook.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getHourOutlook_DewPoint(), ecorePackage.getEDouble(), "dewPoint", null, 0, 1, HourOutlook.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getHourOutlook_CloudCover(), ecorePackage.getEDouble(), "cloudCover", null, 0, 1, HourOutlook.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getHourOutlook_Precipitation(), ecorePackage.getEDouble(), "precipitation", null, 0, 1, HourOutlook.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getHourOutlook_PrecipitationProbability(), ecorePackage.getEDouble(), "precipitationProbability", null, 0, 1, HourOutlook.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getHourOutlook_WindSpeed(), ecorePackage.getEDouble(), "windSpeed", null, 0, 1, HourOutlook.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getHourOutlook_WindGust(), ecorePackage.getEDouble(), "windGust", null, 0, 1, HourOutlook.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getHourOutlook_WindDirection(), ecorePackage.getEDouble(), "windDirection", null, 0, 1, HourOutlook.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getHourOutlook_GlobalRadiation(), ecorePackage.getEDouble(), "globalRadiation", null, 0, 1, HourOutlook.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getHourOutlook_DirectRadiation(), ecorePackage.getEDouble(), "directRadiation", null, 0, 1, HourOutlook.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getHourOutlook_DiffuseRadiation(), ecorePackage.getEDouble(), "diffuseRadiation", null, 0, 1, HourOutlook.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getHourOutlook_SunElevation(), ecorePackage.getEDouble(), "sunElevation", null, 0, 1, HourOutlook.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getHourOutlook_SunAzimuth(), ecorePackage.getEDouble(), "sunAzimuth", null, 0, 1, HourOutlook.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getHourOutlook_WeatherCode(), ecorePackage.getEInt(), "weatherCode", null, 0, 1, HourOutlook.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getHourOutlook_Daylight(), ecorePackage.getEBoolean(), "daylight", null, 0, 1, HourOutlook.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);

		initEClass(dayOutlookEClass, DayOutlook.class, "DayOutlook", !IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);
		initEAttribute(getDayOutlook_Date(), ecorePackage.getEString(), "date", null, 0, 1, DayOutlook.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getDayOutlook_TemperatureMin(), ecorePackage.getEDouble(), "temperatureMin", null, 0, 1, DayOutlook.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getDayOutlook_TemperatureMax(), ecorePackage.getEDouble(), "temperatureMax", null, 0, 1, DayOutlook.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getDayOutlook_Precipitation(), ecorePackage.getEDouble(), "precipitation", null, 0, 1, DayOutlook.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getDayOutlook_PrecipitationProbability(), ecorePackage.getEDouble(), "precipitationProbability", null, 0, 1, DayOutlook.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getDayOutlook_SunshineHours(), ecorePackage.getEDouble(), "sunshineHours", null, 0, 1, DayOutlook.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getDayOutlook_Insolation(), ecorePackage.getEDouble(), "insolation", null, 0, 1, DayOutlook.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getDayOutlook_CloudCoverMean(), ecorePackage.getEDouble(), "cloudCoverMean", null, 0, 1, DayOutlook.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getDayOutlook_WindGustMax(), ecorePackage.getEDouble(), "windGustMax", null, 0, 1, DayOutlook.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getDayOutlook_UvIndexMax(), ecorePackage.getEDouble(), "uvIndexMax", null, 0, 1, DayOutlook.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getDayOutlook_WeatherCode(), ecorePackage.getEInt(), "weatherCode", null, 0, 1, DayOutlook.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getDayOutlook_Sunrise(), ecorePackage.getEDate(), "sunrise", null, 0, 1, DayOutlook.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getDayOutlook_Sunset(), ecorePackage.getEDate(), "sunset", null, 0, 1, DayOutlook.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getDayOutlook_SolarNoon(), ecorePackage.getEDate(), "solarNoon", null, 0, 1, DayOutlook.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getDayOutlook_DaylightHours(), ecorePackage.getEDouble(), "daylightHours", null, 0, 1, DayOutlook.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);

		initEClass(sourceNoteEClass, SourceNote.class, "SourceNote", !IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);
		initEAttribute(getSourceNote_Quantities(), ecorePackage.getEString(), "quantities", null, 0, 1, SourceNote.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getSourceNote_ProviderId(), ecorePackage.getEString(), "providerId", null, 0, 1, SourceNote.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getSourceNote_ProductId(), ecorePackage.getEString(), "productId", null, 0, 1, SourceNote.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getSourceNote_Location(), ecorePackage.getEString(), "location", null, 0, 1, SourceNote.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getSourceNote_StationId(), ecorePackage.getEString(), "stationId", null, 0, 1, SourceNote.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getSourceNote_DistanceMeters(), ecorePackage.getEDouble(), "distanceMeters", null, 0, 1, SourceNote.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getSourceNote_IssuedAt(), ecorePackage.getEDate(), "issuedAt", null, 0, 1, SourceNote.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);

		initEClass(accessEClass, Access.class, "Access", !IS_ABSTRACT, !IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);
		initEAttribute(getAccess_ClientId(), ecorePackage.getEString(), "clientId", null, 0, 1, Access.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getAccess_Secret(), ecorePackage.getEString(), "secret", null, 0, 1, Access.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getAccess_Connection(), ecorePackage.getEString(), "connection", null, 0, 1, Access.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getAccess_LastContact(), ecorePackage.getEDate(), "lastContact", null, 0, 1, Access.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);
		initEAttribute(getAccess_KeptUntil(), ecorePackage.getEDate(), "keptUntil", null, 0, 1, Access.class, !IS_TRANSIENT, !IS_VOLATILE, IS_CHANGEABLE, !IS_UNSETTABLE, !IS_ID, IS_UNIQUE, !IS_DERIVED, IS_ORDERED);

		// Create resource
		createResource(eNS_URI);
	}

} //OutlookPackageImpl
