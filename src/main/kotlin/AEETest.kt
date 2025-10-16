import com.google.api.client.googleapis.auth.oauth2.GoogleCredential
import com.google.api.client.http.javanet.NetHttpTransport
import com.google.api.client.json.gson.GsonFactory
import com.google.api.services.androidmanagement.v1.AndroidManagement
import com.google.api.services.androidmanagement.v1.AndroidManagementScopes
import com.google.api.services.androidmanagement.v1.model.Device
import com.google.api.services.androidmanagement.v1.model.ListDevicesResponse

import java.io.File
import java.io.IOException
import java.util.Collections

/**
 * Kotlin code to demonstrate listing devices using the Android Management API.
 * This code is intended to be run in a JVM environment (like a backend service).
 *
 * Dependencies needed in your build.gradle.kts (or similar):
 * implementation("com.google.api-client:google-api-client:2.5.0")
 * implementation("com.google.oauth-client:google-oauth-client-jetty:1.34.1")
 * implementation("com.google.apis:google-api-services-androidmanagement:v1-rev20240417-2.0.0")
 * implementation("com.google.code.gson:gson:2.10.1")
 */

// Constants for Google API client initialization
private val JSON_FACTORY = GsonFactory.getDefaultInstance()
private val HTTP_TRANSPORT = NetHttpTransport()

/**
 * Lists all devices for a given enterprise, handling pagination.
 *
 * @param service The initialized AndroidManagement service client.
 * @param enterpriseName The name of the enterprise (e.g., "enterprises/LC01234").
 */
@Throws(IOException::class)
fun listDevices(service: AndroidManagement, enterpriseName: String) {
    println("--- Starting device list for enterprise: $enterpriseName ---")

    var nextPageToken: String? = null
    var deviceCount = 0

    do {
        // Build the list request
        val listRequest = service.enterprises().devices().list(enterpriseName)

        // Set the page token for pagination
        listRequest.pageToken = nextPageToken

        // Execute the request
        val response: ListDevicesResponse = listRequest.execute()

        // Process devices on the current page
        val devices: List<Device>? = response.devices

        if (devices.isNullOrEmpty()) {
            println("No devices found in this enterprise.")
            break
        }

        for (device in devices) {
            deviceCount++
            println("\nDevice #$deviceCount:")
            println("  Name: ${device.name}")
            println("  Policy Name: ${device.policyName}")
            println("  State: ${device.state}")
            println("  User: ${device.userName} (${device.user?.accountIdentifier})")
            println("  Model: ${device.hardwareInfo?.brand} ${device.hardwareInfo?.model}")
        }

        // Check for the next page token
        nextPageToken = response.nextPageToken

    } while (nextPageToken != null)

    println("\n--- Completed. Total devices listed: $deviceCount ---")
}

/**
 * Releases a device from EMM by deleting its resource.
 * This action typically triggers a factory reset on the device.
 *
 * @param service The initialized AndroidManagement service client.
 * @param enterpriseName The name of the enterprise (e.g., "enterprises/LC01234").
 * @param deviceId The ID of the device to release (e.g., "deviceId123").
 */
@Throws(IOException::class)
fun releaseDevice(service: AndroidManagement, enterpriseName: String, deviceId: String) {
    // Construct the full resource name for the device
    val deviceName = "$enterpriseName/devices/$deviceId"

    println("--- Attempting to release and factory reset device: $deviceName ---")

    // The delete method is used to remove a device resource, which triggers a device wipe.
    service.enterprises().devices().delete(deviceName).execute()

    // If the execute() call completes without an exception, the deletion/wipe was successfully initiated.
    println("Device $deviceName successfully released and factory reset request initiated.")
}

fun main() {
    // 1. Configuration (REPLACE THESE PLACEHOLDERS)
    val serviceAccountFilePath = "./key.json"
    val enterpriseName = "enterprises/LC03cyifhg"

    try {
        // 2. Load Credentials
        if (!File(serviceAccountFilePath).exists()) {
            throw IllegalArgumentException(
                "Service Account Key file not found at: $serviceAccountFilePath. " +
                        "Please download your JSON key and update the path."
            )
        }

        val credential = GoogleCredential.fromStream(File(serviceAccountFilePath).inputStream())
            .createScoped(Collections.singleton(AndroidManagementScopes.ANDROIDMANAGEMENT))

        // 3. Build the Android Management API Service Client
        val androidManagementService = AndroidManagement.Builder(
            HTTP_TRANSPORT,
            JSON_FACTORY,
            credential
        )
            .setApplicationName("Android-Management-Device-Lister")
            .build()

        releaseDevice(androidManagementService, enterpriseName, "36425fe6d05bb6cd")

        listDevices(androidManagementService, enterpriseName)

    } catch (e: Exception) {
        System.err.println("An error occurred during API execution:")
        e.printStackTrace()
    }
}