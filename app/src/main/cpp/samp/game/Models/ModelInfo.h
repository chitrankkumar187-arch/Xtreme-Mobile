//
// Created by x1y2z on 07.03.2023.
//

#pragma once

#include "PedModelInfo.h"
#include "AtomicModelInfo.h"
#include "VehicleModelInfo.h"
#include "game/Core/Store.h"
#include "game/constants.h"


class CModelInfo {
public:
    static constexpr int32 NUM_MODEL_INFOS = TOTAL_DFF_MODEL_IDS;
    static inline CBaseModelInfo* ms_modelInfoPtrs[NUM_MODEL_INFOS];

    static void injectHooks();

    // 315 was the stock limit; caches with custom skins
    // (e.g. SRP: 328 peds, IDs up to 6628) overflowed the
    // store and corrupted memory. Store is count-based,
    // model IDs themselves live in ms_modelInfoPtrs[20000].
    static constexpr int32_t NUM_PED_MODEL_INFOS = 1024;
    static inline CStore<CPedModelInfo, NUM_PED_MODEL_INFOS> ms_pedModelInfoStore;

    static inline CStore<CAtomicModelInfo, 20000> ms_atomicModelInfoStore;

    // 270 was the stock limit; caches with custom cars
    // (e.g. SRP: 372 vehicles, IDs up to 14050) overflowed
    // the store and corrupted memory.
    static constexpr int32 NUM_VEHICLE_MODEL_INFOS = 1024;
    static inline CStore<CVehicleModelInfo, NUM_VEHICLE_MODEL_INFOS> ms_vehicleModelInfoStore;

    static CPedModelInfo *AddPedModel(int index);

    static CAtomicModelInfo *AddAtomicModel(int index);
    static CDamageAtomicModelInfo* AddDamageAtomicModel(int32 index);
    static CVehicleModelInfo *AddVehicleModel(int index);

    static CBaseModelInfo* GetModelInfo(int index) { return ms_modelInfoPtrs[index]; }
    static auto GetPedModelInfo(int32_t index) { return GetModelInfo(index)->AsPedModelInfoPtr(); }
    static auto GetVehicleModelInfo(int32_t index) { return GetModelInfo(index)->AsVehicleModelInfoPtr(); }
    static void SetModelInfo(int index, CBaseModelInfo* pInfo) { ms_modelInfoPtrs[index] = pInfo; }

    static void Initialise();
};

