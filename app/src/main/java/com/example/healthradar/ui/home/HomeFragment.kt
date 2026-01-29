package com.example.healthradar.ui.home

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.core.app.ActivityCompat
import androidx.fragment.app.Fragment
import com.example.healthradar.R
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MarkerOptions

import com.android.volley.Request
import com.android.volley.toolbox.JsonObjectRequest
import com.android.volley.toolbox.Volley
import org.json.JSONObject

class HomeFragment : Fragment(), OnMapReadyCallback {

    private lateinit var mMap: GoogleMap
    private val LOCATION_PERMISSION_REQUEST_CODE = 1
    // 10.0.2.2 is the IP address of the host machine from the Android emulator
    private val SERVER_URL = "http://10.0.2.2/HealthRadarTracker/index.php"

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_home, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // 1. Greet the User
        val sharedPref = requireActivity().getSharedPreferences("UserPrefs", Context.MODE_PRIVATE)
        val name = sharedPref.getString("REAL_NAME", "User")
        view.findViewById<TextView>(R.id.tvWelcome).text = "Welcome $name"

        // 2. Load Map
        val mapFragment = childFragmentManager.findFragmentById(R.id.map) as? SupportMapFragment
        mapFragment?.getMapAsync(this)
    }

    override fun onMapReady(googleMap: GoogleMap) {
        mMap = googleMap

        // 3. Enable Location
        enableUserLocation()

        // 4. Add Machang Clinic Markers
        val clinics = listOf(
            LatLng(5.7632, 102.2258) to "Machang Hospital",
            LatLng(5.7675, 102.2162) to "Klinik Kesihatan Machang",
            LatLng(5.7648, 102.2186) to "Klinik Perdana Machang",
            LatLng(5.8072, 102.2270) to "Klinik Primer Impian (24 JAM)",
            LatLng(5.7767, 102.2137) to "Klinik Kota Harmoni Machang",
            LatLng(5.7642, 102.2188) to "Klinik Bharu Machang",
            LatLng(5.8310, 102.2254) to "Klinik Kesihatan Labok",
            LatLng(5.8726, 102.2322) to "Klinik Kesihatan Pulai Chondong",
            LatLng(5.7101, 102.2105) to "Klinik Kesihatan Batu 30",
            LatLng(5.7598, 102.2923) to "Klinik Desa Banggol Judah",
            LatLng(5.8284, 102.1957) to "Klinik Kesihatan Joh",
            LatLng(5.7646, 102.2260) to "Klinik Pergigian Machang",
            LatLng(5.7652, 102.2196) to "Klinik Pergigian Dr. Baihaki",
            LatLng(5.7639, 102.2196) to "Klinik Gigi Zuraina",
            LatLng(5.9016, 102.1965) to "Klinik Desa Kg. Bandar"
        )
        for ((pos, title) in clinics) {
            mMap.addMarker(MarkerOptions().position(pos).title(title)
                .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED)))
        }
    }

    private fun enableUserLocation() {
        if (ActivityCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION)
            == PackageManager.PERMISSION_GRANTED) {

            mMap.isMyLocationEnabled = true

            val fusedLocationClient = LocationServices.getFusedLocationProviderClient(requireActivity())
            
            fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
                .addOnSuccessListener { location ->
                    if (location != null) {
                        val currentLatLng = LatLng(location.latitude, location.longitude)
                        mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(currentLatLng, 15f))
                        
                        val locationText = "Lat: %.4f, Lng: %.4f".format(location.latitude, location.longitude)
                        view?.findViewById<TextView>(R.id.tvLocation)?.text = locationText

                        // 5. Automatically send location to server
                        sendLocationToServer(location.latitude, location.longitude)
                    } else {
                        // Machang coordinates as fallback
                        val machang = LatLng(5.765, 102.217)
                        mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(machang, 14f))
                        view?.findViewById<TextView>(R.id.tvLocation)?.text = "Location not found"
                        Toast.makeText(requireContext(), "Location not found, showing Machang", Toast.LENGTH_SHORT).show()
                    }
                }
                .addOnFailureListener {
                    Toast.makeText(requireContext(), "Failed to get location", Toast.LENGTH_SHORT).show()
                }

        } else {
            requestPermissions(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION), LOCATION_PERMISSION_REQUEST_CODE)
        }
    }

    private fun sendLocationToServer(lat: Double, lng: Double) {
        val sharedPref = requireActivity().getSharedPreferences("UserPrefs", Context.MODE_PRIVATE)
        val name = sharedPref.getString("REAL_NAME", "User") ?: "User"

        val queue = Volley.newRequestQueue(requireContext())
        val params = JSONObject()
        params.put("name", name)
        params.put("latitude", lat)
        params.put("longitude", lng)

        val jsonObjectRequest = JsonObjectRequest(Request.Method.POST, SERVER_URL, params,
            { response ->
                // Successfully sent
                // Toast.makeText(requireContext(), "Location updated on server", Toast.LENGTH_SHORT).show()
            },
            { error ->
                // Error sending (Server might be down or URL wrong)
                // Toast.makeText(requireContext(), "Server Sync Error", Toast.LENGTH_SHORT).show()
            }
        )

        queue.add(jsonObjectRequest)
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        if (requestCode == LOCATION_PERMISSION_REQUEST_CODE) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                enableUserLocation()
            } else {
                Toast.makeText(requireContext(), "Permission denied", Toast.LENGTH_SHORT).show()
            }
        }
    }
}