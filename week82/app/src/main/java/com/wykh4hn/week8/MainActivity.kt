package com.wykh4hn.week8

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import android.util.Log
import android.widget.ArrayAdapter
import android.widget.ListView
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class MainActivity : AppCompatActivity(), SensorEventListener {

    lateinit var mSensorManager: SensorManager
    lateinit var lsSensorList: ListView
    lateinit var txtSensorValues: TextView
    var mSensor: Sensor? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.sensor_layout)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        txtSensorValues = findViewById(R.id.txtSensorValues)

        mSensorManager = getSystemService(SENSOR_SERVICE) as SensorManager
        val deviceSensors: List<Sensor> = mSensorManager.getSensorList(Sensor.TYPE_ALL)
        Log.v("Sensors", "Total sensors: ${deviceSensors.size}")

        val strList: MutableList<String> = ArrayList()
        deviceSensors.forEach {
            Log.v("Sensors", "Sensor names: $it")
            strList.add(it.name)
        }

        lsSensorList = findViewById(R.id.lsSensorList)
        val arr = ArrayAdapter(this, R.layout.template_layout, strList)
        lsSensorList.adapter = arr

        mSensor = mSensorManager.getDefaultSensor(Sensor.TYPE_PROXIMITY)
        if (mSensor == null) {
            txtSensorValues.text = "Thắc mắc: Thiết bị không hỗ trợ Cảm biến tiệm cận (Proximity)!"
        }
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event == null) return
        val distance = event.values[0]
        if (event.sensor.type == Sensor.TYPE_PROXIMITY) {
            txtSensorValues.text = "Khoảng cách tiệm cận: $distance cm"
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
    }

    override fun onResume() {
        super.onResume()
        mSensorManager.registerListener(this, mSensor, SensorManager.SENSOR_DELAY_NORMAL)
    }

    override fun onPause() {
        super.onPause()
        mSensorManager.unregisterListener(this)
    }
}