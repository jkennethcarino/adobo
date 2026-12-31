package dev.jkcarino.extension.all.installedapps;

import android.annotation.SuppressLint;
import android.annotation.TargetApi;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.ComponentInfo;
import android.content.pm.InstrumentationInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.ProviderInfo;
import android.content.pm.ResolveInfo;
import android.os.Build;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@SuppressWarnings("unused")
public final class HideInstalledAppsPatch {

    private static boolean hideUserInstalledApps;
    private static boolean hideSystemInstalledApps;
    private static boolean hidePatchedApp;
    private static String includedPackages;
    private static String excludedPackages;
    private static String patchedPackageName;
    private static volatile Set<String> includedPackageSet;
    private static volatile Set<String> excludedPackageSet;

    private HideInstalledAppsPatch() {
    }

    static <T> List<T> emptyResult() {
        return new ArrayList<>(0);
    }

    /**
     * Returns whether all installed apps are hidden, with no included exceptions.
     *
     * @return true if both user-installed and system apps are hidden and no packages are
     * always included
     */
    static boolean areAllInstalledAppsHidden() {
        return hideUserInstalledApps
                && hideSystemInstalledApps
                && (hidePatchedApp || !isIncluded(patchedPackageName))
                && getIncludedPackages().isEmpty();
    }

    /**
     * Returns whether a package is in the included package names list, or is the patched app.
     *
     * @param packageName the package name to check
     * @return true if the package should always be included in results
     */
    private static boolean isIncluded(String packageName) {
        if (packageName == null) {
            return false;
        }
        return packageName.equals(patchedPackageName)
                || getIncludedPackages().contains(packageName);
    }

    /**
     * Returns whether a package is in the excluded package names list.
     *
     * @param packageName the package name to check
     * @return true if the package should always be excluded from results
     */
    private static boolean isExcluded(String packageName) {
        return packageName != null && getExcludedPackages().contains(packageName);
    }

    /**
     * Returns the configured included package names.
     *
     * @return the set of included package names
     */
    private static Set<String> getIncludedPackages() {
        Set<String> result = includedPackageSet;
        if (result != null) {
            return result;
        }

        result = parsePackageNames(includedPackages);
        includedPackageSet = result;
        return result;
    }

    /**
     * Returns the configured excluded package names.
     *
     * @return the set of excluded package names
     */
    private static Set<String> getExcludedPackages() {
        Set<String> result = excludedPackageSet;
        if (result != null) {
            return result;
        }

        result = parsePackageNames(excludedPackages);
        excludedPackageSet = result;
        return result;
    }

    /**
     * Parses a comma-separated list of package names into an immutable set.
     *
     * @param configuredPackages the comma-separated package names
     * @return an immutable set of package names
     */
    private static Set<String> parsePackageNames(String configuredPackages) {
        Set<String> packages = new HashSet<>();
        if (configuredPackages != null && !configuredPackages.isEmpty()) {
            Collections.addAll(packages, configuredPackages.split(","));
        }
        return Collections.unmodifiableSet(packages);
    }

    /**
     * Returns whether an application is a system app, including updated system apps.
     *
     * @param applicationInfo the application info to check
     * @return true if the application is a system app
     */
    private static boolean isSystemApp(ApplicationInfo applicationInfo) {
        if (applicationInfo == null) {
            return false;
        }
        return (applicationInfo.flags & (
                ApplicationInfo.FLAG_SYSTEM | ApplicationInfo.FLAG_UPDATED_SYSTEM_APP)) != 0;
    }

    /**
     * Returns whether a package should be hidden from results.
     *
     * @param packageName     the package name
     * @param applicationInfo the application info used to determine the app type
     * @return true if the package should be hidden
     */
    private static boolean shouldHide(String packageName, ApplicationInfo applicationInfo) {
        if (isExcluded(packageName)) {
            return true;
        }
        if (hidePatchedApp
                && patchedPackageName != null
                && !patchedPackageName.isEmpty()
                && patchedPackageName.equals(packageName)) {
            return true;
        }
        if (isIncluded(packageName)) {
            return false;
        }
        if (applicationInfo == null) {
            // Fail closed when the app type cannot be determined.
            return hideUserInstalledApps || hideSystemInstalledApps;
        }
        return isSystemApp(applicationInfo)
                ? hideSystemInstalledApps
                : hideUserInstalledApps;
    }

    /**
     * Returns whether an installed application should be hidden from results.
     *
     * @param application the application to check
     * @return true if the application should be hidden
     */
    private static boolean shouldHide(ApplicationInfo application) {
        return isFilteringNeeded()
                && (application == null
                || shouldHide(application.packageName, application));
    }

    /**
     * Returns whether a package should be hidden from results.
     *
     * @param packageInfo the package information to check
     * @return true if the package should be hidden
     */
    private static boolean shouldHide(PackageInfo packageInfo) {
        return isFilteringNeeded()
                && (packageInfo == null
                || shouldHide(packageInfo.packageName, packageInfo.applicationInfo));
    }

    /**
     * Returns the component information of a resolved component.
     *
     * @param resolveInfo the resolved component
     * @return the component information, or null if unavailable
     */
    private static ComponentInfo getComponentInfo(ResolveInfo resolveInfo) {
        if (resolveInfo == null) {
            return null;
        }
        if (resolveInfo.activityInfo != null) {
            return resolveInfo.activityInfo;
        }
        if (resolveInfo.serviceInfo != null) {
            return resolveInfo.serviceInfo;
        }
        return resolveInfo.providerInfo;
    }

    /**
     * Returns whether a component should be hidden from results.
     *
     * @param componentInfo the component to check
     * @return true if the component should be hidden
     */
    private static boolean shouldHide(ComponentInfo componentInfo) {
        return isFilteringNeeded()
                && (componentInfo == null
                || shouldHide(componentInfo.packageName, componentInfo.applicationInfo));
    }

    /**
     * Returns whether a resolved component should be hidden from results.
     *
     * @param resolveInfo the resolved component to check
     * @return true if the component should be hidden
     */
    private static boolean shouldHide(ResolveInfo resolveInfo) {
        return isFilteringNeeded()
                && (resolveInfo == null || shouldHide(getComponentInfo(resolveInfo)));
    }

    /**
     * Returns application information for a package, used when a list entry does not carry it.
     *
     * @param manager     the {@link PackageManager} instance to query
     * @param packageName the package name
     * @return the application information, or null if unavailable
     */
    private static ApplicationInfo getApplicationInfo(
            PackageManager manager,
            String packageName) {
        if (manager == null || packageName == null) {
            return null;
        }
        try {
            return manager.getApplicationInfo(packageName, 0);
        } catch (PackageManager.NameNotFoundException ex) {
            return null;
        }
    }

    /**
     * Returns whether an instrumentation should be hidden from results.
     *
     * @param manager         the {@link PackageManager} instance to query
     * @param instrumentation the instrumentation to check
     * @return true if the instrumentation should be hidden
     */
    private static boolean shouldHide(
            PackageManager manager,
            InstrumentationInfo instrumentation) {
        if (!isFilteringNeeded()) {
            return false;
        }
        if (instrumentation == null) {
            return true;
        }
        if (shouldHide(
                instrumentation.packageName,
                getApplicationInfo(manager, instrumentation.packageName))) {
            return true;
        }
        String targetPackage = instrumentation.targetPackage;
        return targetPackage != null
                && shouldHide(
                targetPackage,
                getApplicationInfo(manager, targetPackage));
    }

    /**
     * Returns whether filtering is necessary.
     *
     * @return true if any app type is hidden or packages are excluded
     */
    private static boolean isFilteringNeeded() {
        return hideUserInstalledApps
                || hideSystemInstalledApps
                || hidePatchedApp
                || !getExcludedPackages().isEmpty();
    }

    /**
     * Filters installed applications.
     *
     * @param applications the applications to filter
     * @return the filtered applications
     */
    static List<ApplicationInfo> filterApplications(List<ApplicationInfo> applications) {
        if (applications == null || !isFilteringNeeded()) {
            return applications;
        }

        List<ApplicationInfo> filtered = new ArrayList<>(applications.size());
        for (ApplicationInfo application : applications) {
            if (!shouldHide(application)) {
                filtered.add(application);
            }
        }
        return filtered;
    }

    /**
     * Filters package information.
     *
     * @param packages the package information to filter
     * @return the filtered package information
     */
    static List<PackageInfo> filterPackages(List<PackageInfo> packages) {
        if (packages == null || !isFilteringNeeded()) {
            return packages;
        }

        List<PackageInfo> filtered = new ArrayList<>(packages.size());
        for (PackageInfo packageInfo : packages) {
            if (!shouldHide(packageInfo)) {
                filtered.add(packageInfo);
            }
        }
        return filtered;
    }

    /**
     * Filters resolved components.
     *
     * @param results the resolved components to filter
     * @return the filtered resolved components
     */
    static List<ResolveInfo> filterResolveInfo(List<ResolveInfo> results) {
        if (results == null || !isFilteringNeeded()) {
            return results;
        }

        List<ResolveInfo> filtered = new ArrayList<>(results.size());
        for (ResolveInfo resolveInfo : results) {
            if (!shouldHide(resolveInfo)) {
                filtered.add(resolveInfo);
            }
        }
        return filtered;
    }

    /**
     * Filters content providers.
     *
     * @param providers the providers to filter
     * @return the filtered providers
     */
    static List<ProviderInfo> filterProviders(List<ProviderInfo> providers) {
        if (providers == null || !isFilteringNeeded()) {
            return providers;
        }

        List<ProviderInfo> filtered = new ArrayList<>(providers.size());
        for (ProviderInfo providerInfo : providers) {
            if (!shouldHide(providerInfo)) {
                filtered.add(providerInfo);
            }
        }
        return filtered;
    }

    /**
     * Filters instrumentations.
     *
     * @param manager the {@link PackageManager} instance to query for app information
     * @param results the instrumentations to filter
     * @return the filtered instrumentations
     */
    static List<InstrumentationInfo> filterInstrumentation(
            PackageManager manager,
            List<InstrumentationInfo> results) {
        if (results == null || !isFilteringNeeded()) {
            return results;
        }

        List<InstrumentationInfo> filtered = new ArrayList<>(results.size());
        for (InstrumentationInfo instrumentation : results) {
            if (!shouldHide(manager, instrumentation)) {
                filtered.add(instrumentation);
            }
        }
        return filtered;
    }

    /**
     * Returns all installed applications, or an empty list if hiding all installed apps.
     *
     * @param manager the {@link PackageManager} instance to delegate to
     * @param flags   additional option flags
     * @return the filtered list of installed applications
     */
    public static List<ApplicationInfo> getInstalledApplications(
            PackageManager manager,
            int flags) {
        if (areAllInstalledAppsHidden()) {
            return emptyResult();
        }
        return filterApplications(manager.getInstalledApplications(flags));
    }

    /**
     * Returns all installed packages, or an empty list if hiding all installed apps.
     *
     * @param manager the {@link PackageManager} instance to delegate to
     * @param flags   additional option flags
     * @return the filtered list of installed packages
     */
    public static List<PackageInfo> getInstalledPackages(PackageManager manager, int flags) {
        if (areAllInstalledAppsHidden()) {
            return emptyResult();
        }
        return filterPackages(manager.getInstalledPackages(flags));
    }

    /**
     * Returns packages holding any of the requested permissions, or an empty list if hiding all
     * installed apps.
     *
     * @param manager     the {@link PackageManager} instance to delegate to
     * @param permissions the requested permissions
     * @param flags       additional option flags
     * @return the filtered list of packages
     */
    public static List<PackageInfo> getPackagesHoldingPermissions(
            PackageManager manager,
            String[] permissions,
            int flags) {
        if (areAllInstalledAppsHidden()) {
            return emptyResult();
        }
        return filterPackages(manager.getPackagesHoldingPermissions(permissions, flags));
    }

    /**
     * Returns preferred packages, or an empty list if hiding all installed apps.
     *
     * @param manager the {@link PackageManager} instance to delegate to
     * @param flags   additional option flags
     * @return the filtered list of preferred packages
     */
    @SuppressWarnings("deprecation")
    public static List<PackageInfo> getPreferredPackages(PackageManager manager, int flags) {
        if (areAllInstalledAppsHidden()) {
            return emptyResult();
        }
        return filterPackages(manager.getPreferredPackages(flags));
    }

    /**
     * Returns activities matching an intent, or an empty list if hiding all installed apps.
     *
     * @param manager the {@link PackageManager} instance to delegate to
     * @param intent  the intent to resolve
     * @param flags   additional option flags
     * @return the filtered list of matching activities
     */
    public static List<ResolveInfo> queryIntentActivities(
            PackageManager manager,
            Intent intent,
            int flags) {
        if (areAllInstalledAppsHidden()) {
            return emptyResult();
        }
        return filterResolveInfo(manager.queryIntentActivities(intent, flags));
    }

    /**
     * Returns activities matching an intent with specific activities preferred, or an empty list
     * if hiding all installed apps.
     *
     * @param manager   the {@link PackageManager} instance to delegate to
     * @param caller    the calling component
     * @param specifics intents for specific activities
     * @param intent    the intent to resolve
     * @param flags     additional option flags
     * @return the filtered list of matching activities
     */
    public static List<ResolveInfo> queryIntentActivityOptions(
            PackageManager manager,
            ComponentName caller,
            Intent[] specifics,
            Intent intent,
            int flags) {
        if (areAllInstalledAppsHidden()) {
            return emptyResult();
        }
        return filterResolveInfo(
                manager.queryIntentActivityOptions(caller, specifics, intent, flags));
    }

    /**
     * Returns broadcast receivers matching an intent, or an empty list if hiding all installed
     * apps.
     *
     * @param manager the {@link PackageManager} instance to delegate to
     * @param intent  the intent to resolve
     * @param flags   additional option flags
     * @return the filtered list of matching receivers
     */
    public static List<ResolveInfo> queryBroadcastReceivers(
            PackageManager manager,
            Intent intent,
            int flags) {
        if (areAllInstalledAppsHidden()) {
            return emptyResult();
        }
        return filterResolveInfo(manager.queryBroadcastReceivers(intent, flags));
    }

    /**
     * Returns services matching an intent, or an empty list if hiding all installed apps.
     *
     * @param manager the {@link PackageManager} instance to delegate to
     * @param intent  the intent to resolve
     * @param flags   additional option flags
     * @return the filtered list of matching services
     */
    public static List<ResolveInfo> queryIntentServices(
            PackageManager manager,
            Intent intent,
            int flags) {
        if (areAllInstalledAppsHidden()) {
            return emptyResult();
        }
        return filterResolveInfo(manager.queryIntentServices(intent, flags));
    }

    /**
     * Returns content providers matching an intent, or an empty list if hiding all installed apps.
     *
     * @param manager the {@link PackageManager} instance to delegate to
     * @param intent  the intent to resolve
     * @param flags   additional option flags
     * @return the filtered list of matching content providers
     */
    public static List<ResolveInfo> queryIntentContentProviders(
            PackageManager manager,
            Intent intent,
            int flags) {
        if (areAllInstalledAppsHidden()) {
            return emptyResult();
        }
        return filterResolveInfo(manager.queryIntentContentProviders(intent, flags));
    }

    /**
     * Returns content providers matching a process and UID, or an empty list if all installed apps
     * are hidden.
     *
     * @param manager     the {@link PackageManager} instance to delegate to
     * @param processName the process name to match, or null for all providers
     * @param uid         the UID owning the process, used when processName is non-null
     * @param flags       additional option flags
     * @return the filtered list of matching content providers
     */
    public static List<ProviderInfo> queryContentProviders(
            PackageManager manager,
            String processName,
            int uid,
            int flags) {
        if (areAllInstalledAppsHidden()) {
            return emptyResult();
        }
        return filterProviders(manager.queryContentProviders(processName, uid, flags));
    }

    /**
     * Returns available instrumentations, or an empty list if all installed apps are hidden.
     *
     * @param manager       the {@link PackageManager} instance to delegate to
     * @param targetPackage the target package to match, or null for all instrumentations
     * @param flags         additional option flags
     * @return the filtered list of instrumentations
     */
    public static List<InstrumentationInfo> queryInstrumentation(
            PackageManager manager,
            String targetPackage,
            int flags) {
        if (areAllInstalledAppsHidden()) {
            return emptyResult();
        }
        return filterInstrumentation(
                manager,
                manager.queryInstrumentation(targetPackage, flags));
    }

    @SuppressLint("UseRequiresApi")
    @SuppressWarnings("unused")
    public static final class Api33Impl {

        private Api33Impl() {
        }

        /**
         * Returns all installed applications, or an empty list if hiding all installed apps.
         *
         * @param manager the {@link PackageManager} instance to delegate to
         * @param flags   additional option flags
         * @return the filtered list of installed applications
         */
        @TargetApi(Build.VERSION_CODES.TIRAMISU)
        public static List<ApplicationInfo> getInstalledApplications(
                PackageManager manager,
                PackageManager.ApplicationInfoFlags flags) {
            if (HideInstalledAppsPatch.areAllInstalledAppsHidden()) {
                return HideInstalledAppsPatch.emptyResult();
            }
            return HideInstalledAppsPatch.filterApplications(
                    manager.getInstalledApplications(flags));
        }

        /**
         * Returns all installed packages, or an empty list if hiding all installed apps.
         *
         * @param manager the {@link PackageManager} instance to delegate to
         * @param flags   additional option flags
         * @return the filtered list of installed packages
         */
        @TargetApi(Build.VERSION_CODES.TIRAMISU)
        public static List<PackageInfo> getInstalledPackages(
                PackageManager manager,
                PackageManager.PackageInfoFlags flags) {
            if (HideInstalledAppsPatch.areAllInstalledAppsHidden()) {
                return HideInstalledAppsPatch.emptyResult();
            }
            return HideInstalledAppsPatch.filterPackages(
                    manager.getInstalledPackages(flags));
        }

        /**
         * Returns packages holding any of the requested permissions, or an empty list if hiding all
         * installed apps.
         *
         * @param manager     the {@link PackageManager} instance to delegate to
         * @param permissions the requested permissions
         * @param flags       additional option flags
         * @return the filtered list of packages
         */
        @TargetApi(Build.VERSION_CODES.TIRAMISU)
        public static List<PackageInfo> getPackagesHoldingPermissions(
                PackageManager manager,
                String[] permissions,
                PackageManager.PackageInfoFlags flags) {
            if (HideInstalledAppsPatch.areAllInstalledAppsHidden()) {
                return HideInstalledAppsPatch.emptyResult();
            }
            return HideInstalledAppsPatch.filterPackages(
                    manager.getPackagesHoldingPermissions(permissions, flags));
        }

        /**
         * Returns activities matching an intent, or an empty list if hiding all installed apps.
         *
         * @param manager the {@link PackageManager} instance to delegate to
         * @param intent  the intent to resolve
         * @param flags   additional option flags
         * @return the filtered list of matching activities
         */
        @TargetApi(Build.VERSION_CODES.TIRAMISU)
        public static List<ResolveInfo> queryIntentActivities(
                PackageManager manager,
                Intent intent,
                PackageManager.ResolveInfoFlags flags) {
            if (HideInstalledAppsPatch.areAllInstalledAppsHidden()) {
                return HideInstalledAppsPatch.emptyResult();
            }
            return HideInstalledAppsPatch.filterResolveInfo(
                    manager.queryIntentActivities(intent, flags));
        }

        /**
         * Returns activities matching an intent with specific activities preferred, or an empty list
         * if hiding all installed apps.
         *
         * @param manager   the {@link PackageManager} instance to delegate to
         * @param caller    the calling component
         * @param specifics intents for specific activities
         * @param intent    the intent to resolve
         * @param flags     additional option flags
         * @return the filtered list of matching activities
         */
        @TargetApi(Build.VERSION_CODES.TIRAMISU)
        public static List<ResolveInfo> queryIntentActivityOptions(
                PackageManager manager,
                ComponentName caller,
                List<Intent> specifics,
                Intent intent,
                PackageManager.ResolveInfoFlags flags) {
            if (HideInstalledAppsPatch.areAllInstalledAppsHidden()) {
                return HideInstalledAppsPatch.emptyResult();
            }
            return HideInstalledAppsPatch.filterResolveInfo(
                    manager.queryIntentActivityOptions(caller, specifics, intent, flags));
        }

        /**
         * Returns broadcast receivers matching an intent, or an empty list if hiding all installed
         * apps.
         *
         * @param manager the {@link PackageManager} instance to delegate to
         * @param intent  the intent to resolve
         * @param flags   additional option flags
         * @return the filtered list of matching receivers
         */
        @TargetApi(Build.VERSION_CODES.TIRAMISU)
        public static List<ResolveInfo> queryBroadcastReceivers(
                PackageManager manager,
                Intent intent,
                PackageManager.ResolveInfoFlags flags) {
            if (HideInstalledAppsPatch.areAllInstalledAppsHidden()) {
                return HideInstalledAppsPatch.emptyResult();
            }
            return HideInstalledAppsPatch.filterResolveInfo(
                    manager.queryBroadcastReceivers(intent, flags));
        }

        /**
         * Returns services matching an intent, or an empty list if hiding all installed apps.
         *
         * @param manager the {@link PackageManager} instance to delegate to
         * @param intent  the intent to resolve
         * @param flags   additional option flags
         * @return the filtered list of matching services
         */
        @TargetApi(Build.VERSION_CODES.TIRAMISU)
        public static List<ResolveInfo> queryIntentServices(
                PackageManager manager,
                Intent intent,
                PackageManager.ResolveInfoFlags flags) {
            if (HideInstalledAppsPatch.areAllInstalledAppsHidden()) {
                return HideInstalledAppsPatch.emptyResult();
            }
            return HideInstalledAppsPatch.filterResolveInfo(
                    manager.queryIntentServices(intent, flags));
        }

        /**
         * Returns content providers matching an intent, or an empty list if hiding all installed apps.
         *
         * @param manager the {@link PackageManager} instance to delegate to
         * @param intent  the intent to resolve
         * @param flags   additional option flags
         * @return the filtered list of matching content providers
         */
        @TargetApi(Build.VERSION_CODES.TIRAMISU)
        public static List<ResolveInfo> queryIntentContentProviders(
                PackageManager manager,
                Intent intent,
                PackageManager.ResolveInfoFlags flags) {
            if (HideInstalledAppsPatch.areAllInstalledAppsHidden()) {
                return HideInstalledAppsPatch.emptyResult();
            }
            return HideInstalledAppsPatch.filterResolveInfo(
                    manager.queryIntentContentProviders(intent, flags));
        }

        /**
         * Returns content providers matching a process and UID, or an empty list if all installed apps
         * are hidden.
         *
         * @param manager     the {@link PackageManager} instance to delegate to
         * @param processName the process name to match, or null for all providers
         * @param uid         the UID owning the process, used when processName is non-null
         * @param flags       additional option flags
         * @return the filtered list of matching content providers
         */
        @TargetApi(Build.VERSION_CODES.TIRAMISU)
        public static List<ProviderInfo> queryContentProviders(
                PackageManager manager,
                String processName,
                int uid,
                PackageManager.ComponentInfoFlags flags) {
            if (HideInstalledAppsPatch.areAllInstalledAppsHidden()) {
                return HideInstalledAppsPatch.emptyResult();
            }
            return HideInstalledAppsPatch.filterProviders(
                    manager.queryContentProviders(processName, uid, flags));
        }
    }
}
