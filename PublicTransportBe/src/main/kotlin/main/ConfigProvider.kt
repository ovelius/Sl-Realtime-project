package main

import configFromResourceFile
import se.locutus.proto.Ng
import se.locutus.proto.variableSetting
import se.locutus.reportStat
import writeConfigReturnNew
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ConfigProvider(var config : Ng.ServerSideConfig) {

    @Inject
    constructor() : this(configFromResourceFile()) {
    }

    fun reload() {
        config = configFromResourceFile()
        reportStat("Loaded ${legacyCount()} legacy mappings.")
    }

    fun storeNew(jsonConfig : String) {
       config = writeConfigReturnNew(jsonConfig)
    }

    fun operatorIconUrl(operator: Ng.ResRobotOperatorEnum) : String? {
        return config.operatorIconUrlsMap[operator.toString()]
    }

    fun colorFromConfig(operator: Ng.ResRobotOperatorEnum, key : String) : Int? {
        val configKey = "${operator}_$key"
        return config.hardcodedColorMappingsMap[configKey]
    }

    fun readIntValueOrDefault(key : String, default : Int) : Int {
        val value = config.variableSettingsMap[key]
        if (value != null) {
            return value.intValue
        }
        reportStat("missing_int_key_'${key}'_default_${default}")
        return default
    }

    fun readStringValueOrDefault(key : String, default : String) : String {
        val value = config.variableSettingsMap[key]
        if (value != null) {
            return value.strValue
        }
        reportStat("missing_str_key_'${key}'_default_${default}")
        return default
    }

    fun legacyMapping(sid : Long) : String? {
        return config.legacyStopMappingMap[sid]
    }

    fun legacyCount() : Int {
        return config.legacyStopMappingCount
    }

    fun overrideIntVariableForTest(key : String, value : Int) {
        val builder = config.toBuilder()
        builder.putVariableSettings(key, variableSetting { intValue = value })
        config = builder.build()
    }
}