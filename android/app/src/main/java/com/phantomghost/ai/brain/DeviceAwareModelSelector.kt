package com.phantomghost.ai.brain

/**
 * Device-aware model selection primitives.
 * A model is recommended only after its runtime and minimum hardware
 * requirements have been measured on real devices.
 */
enum class ModelTier(val rank: Int, val label: String) {
    LIGHTWEIGHT(1, "Lightweight"),
    STANDARD(2, "Standard"),
    ADVANCED(3, "Advanced"),
    SERVER_CLASS(4, "Server class")
}

data class DeviceCapabilitySnapshot(
    val totalRamBytes: Long,
    val availableRamBytes: Long,
    val freeStorageBytes: Long,
    val supportedRuntimeIds: Set<String>,
    val deviceLabel: String? = null
)

data class ModelRuntimeProfile(
    val modelId: String,
    val tier: ModelTier,
    val runtimeId: String,
    val minimumAvailableRamBytes: Long? = null,
    val recommendedAvailableRamBytes: Long? = null,
    val requiredFreeStorageBytes: Long? = null,
    val benchmarkVerified: Boolean = false
)

enum class ModelFit {
    RECOMMENDED,
    POSSIBLE_BUT_UNVERIFIED,
    INSUFFICIENT_RAM,
    INSUFFICIENT_STORAGE,
    RUNTIME_UNAVAILABLE,
    NOT_BENCHMARKED
}

data class ModelFitResult(
    val modelId: String,
    val tier: ModelTier,
    val fit: ModelFit,
    val explanation: String
)

object DeviceAwareModelSelector {
    /** Assessment only: this never downloads, installs or executes a model. */
    fun assess(
        device: DeviceCapabilitySnapshot,
        profiles: List<ModelRuntimeProfile>
    ): List<ModelFitResult> = profiles.map { profile ->
        when {
            profile.runtimeId !in device.supportedRuntimeIds ->
                ModelFitResult(profile.modelId, profile.tier, ModelFit.RUNTIME_UNAVAILABLE,
                    "This device has no configured runtime for this model.")

            profile.requiredFreeStorageBytes != null &&
                device.freeStorageBytes < profile.requiredFreeStorageBytes ->
                ModelFitResult(profile.modelId, profile.tier, ModelFit.INSUFFICIENT_STORAGE,
                    "Available storage is below the model's verified requirement.")

            profile.minimumAvailableRamBytes != null &&
                device.availableRamBytes < profile.minimumAvailableRamBytes ->
                ModelFitResult(profile.modelId, profile.tier, ModelFit.INSUFFICIENT_RAM,
                    "Available memory is below the model's verified minimum.")

            !profile.benchmarkVerified ||
                profile.minimumAvailableRamBytes == null ||
                profile.requiredFreeStorageBytes == null ->
                ModelFitResult(profile.modelId, profile.tier, ModelFit.NOT_BENCHMARKED,
                    "Hardware requirements have not yet been verified on real devices.")

            else ->
                ModelFitResult(profile.modelId, profile.tier, ModelFit.RECOMMENDED,
                    "Verified minimum requirements are met. Actual speed may vary.")
        }
    }.sortedWith(
        compareByDescending<ModelFitResult> {
            it.fit == ModelFit.RECOMMENDED
        }.thenByDescending { it.tier.rank }
    )
}
