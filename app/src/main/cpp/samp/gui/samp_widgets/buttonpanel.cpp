#include "main.h"
#include "gui/gui.h"
#include "game/game.h"
#include "net/netgame.h"
#include "net/localplayer.h"
#include "playertablist.h"
#include "util/CUtil.h"
#include "game/Mobile/MobileSettings/MobileSettings.h"
#include "game/Coronas.h"
#include "game/Models/ModelInfo.h"

extern UI* pUI;
extern CNetGame* pNetGame;
extern CGame* pGame;

bool bNeedEnterVehicle = false;
bool OpenButton = false;
int Tab = 0;

ButtonPanel::ButtonPanel()
    : Layout(Orientation::HORIZONTAL)
{
    //==================================================
    // Standard buttons
    //==================================================

    m_bTab =
        new Button(
            "TAB",
            UISettings::fontSize() / 2
        );

    m_bOpen =
        new OButton(
            ">>",
            UISettings::fontSize() / 2
        );

    CButton* m_bClose =
        new CButton(
            "<<",
            UISettings::fontSize() / 2
        );

    m_bAlt =
        new Button(
            "ALT",
            UISettings::fontSize() / 2
        );

    CButton* m_bEsc =
        new CButton(
            "ESC",
            UISettings::fontSize() / 2
        );

    CButton* m_bSV =
        new CButton(
            "SV",
            UISettings::fontSize() / 2
        );

    m_bH =
        new CButton(
            "H",
            UISettings::fontSize() / 2
        );

    CButton* m_bY =
        new CButton(
            "Y",
            UISettings::fontSize() / 2
        );

    CButton* m_bN =
        new CButton(
            "N",
            UISettings::fontSize() / 2
        );

    CButton* m_bF =
        new CButton(
            "F",
            UISettings::fontSize() / 2
        );

    CButton* m_bP =
        new CButton(
            "+",
            UISettings::fontSize() / 2
        );

    //==================================================
    // Existing passenger button
    //==================================================

    m_bG =
        new CButton(
            "G",
            UISettings::fontSize() / 2
        );

    // Existing texture from SAMP texture database.
    RwTexture* passengerTexture =
        (RwTexture*)CUtil::LoadTextureFromDB(
            "samp",
            "gtexture"
        );

    m_bG->setTexture(passengerTexture);

    // Hide the "G" text and use the icon instead.
    m_bG->setTextureMode(true);

    // Allow G to render even when OpenButton is false.
    m_bG->setAVisible(true);

    // Start hidden. game.cpp will update this every frame.
    m_bG->setVisible(false);

    //==================================================
    // Engine start/stop button (shown while driving)
    //==================================================

    m_bEngine =
        new CButton(
            "ENGINE",
            UISettings::fontSize() / 3
        );

    m_bEngine->setAVisible(true);
    m_bEngine->setIconType(1);
    m_bEngine->setVisible(false);

    m_bEngine->setCallback([this]()
    {
        if (m_bEngine->visible() && pNetGame)
            pNetGame->SendChatCommand("/vengine");
    });

    // Vehicle lock button (shown while driving)
    m_bLock = new CButton("LOCK", UISettings::fontSize() / 3);
    m_bLock->setAVisible(true);
    m_bLock->setIconType(2);
    m_bLock->setVisible(false);
    m_bLock->setCallback([this]()
    {
        if (m_bLock->visible() && pNetGame)
            pNetGame->SendChatCommand("/vlock");
    });

    // Vehicle lights button (shown while driving)
    m_bLights = new CButton("LIGHTS", UISettings::fontSize() / 3);
    m_bLights->setAVisible(true);
    m_bLights->setIconType(3);
    m_bLights->setVisible(false);
    m_bLights->setCallback([this]()
    {
        if (m_bLights->visible() && pNetGame)
            pNetGame->SendChatCommand("/vlights");
    });

    // Speedometer (bottom corner, shown while driving)
    m_bInteract = new CButton("USE", UISettings::fontSize() / 3);
    m_bInteract->setAVisible(true);
    m_bInteract->setIconType(4);
    m_bInteract->setVisible(false);
    m_bInteract->setHoldCallback([this]()
    {
        if (pNetGame)
            pNetGame->SendChatCommand("/vehmenu");
    });

    m_bIndLeft = new CButton("INDL", UISettings::fontSize() / 3);
    m_bIndLeft->setAVisible(true);
    m_bIndLeft->setIconType(5);
    m_bIndLeft->setCallback([this]()
    {
        if (pNetGame) pNetGame->SendChatCommand("/vind left");
    });
    m_bIndRight = new CButton("INDR", UISettings::fontSize() / 3);
    m_bIndRight->setAVisible(true);
    m_bIndRight->setIconType(6);
    m_bIndRight->setCallback([this]()
    {
        if (pNetGame) pNetGame->SendChatCommand("/vind right");
    });

    m_speedo = new Label("0 km/h", ImColor(0xFF, 0xD5, 0x4A), true,
        UISettings::fontSize());
    m_speedo->setVisible(false);

    //==================================================
    // Existing other buttons
    //==================================================

    CButton* m_bFOOD =
        new CButton(
            "FOOD",
            UISettings::fontSize() / 2
        );

    CButton* m_bGPS =
        new CButton(
            "GPS",
            UISettings::fontSize() / 2
        );

    CButton* m_bD =
        new CButton(
            "D",
            UISettings::fontSize() / 2
        );

    CButton* m_bUSE =
        new CButton(
            "USE",
            UISettings::fontSize() / 2
        );

    CButton* m_b2 =
        new CButton(
            "2",
            UISettings::fontSize() / 2
        );

    //==================================================
    // Callbacks
    //==================================================

    m_bSV->setCallback([]()
    {
        if (!pNetGame)
            return;

        CPlayerPool* pool =
            pNetGame->GetPlayerPool();

        if (!pool)
            return;

        CLocalPlayer* lp =
            pool->GetLocalPlayer();

        if (!lp)
            return;

        lp->ProcessDriveByExitHead();
    });


    m_bTab->setCallback([]()
    {
        if (Tab == 0)
        {
            if (pUI)
            {
                pUI->playertablist()->show();
                Tab = 1;
            }
        }
        else
        {
            Tab = 0;
        }
    });


    m_bOpen->setCallback([]()
    {
        OpenButton = true;
    });


    m_bClose->setCallback([]()
    {
        OpenButton = false;
    });


    m_bAlt->setCallback([this]()
    {
        if (m_bAlt->visible())
        {
            LocalPlayerKeys
                .bKeys[ePadKeys::KEY_WALK] = true;
        }
    });


    m_bEsc->setCallback([m_bEsc]()
    {
        if (pNetGame && m_bEsc->visible())
        {
            CTextDrawPool* pTextDrawPool =
                pNetGame->GetTextDrawPool();

            if (pTextDrawPool)
            {
                pTextDrawPool->SetSelectState(
                    false,
                    0
                );
            }
        }
    });


    m_bH->setCallback([this]()
    {
        if (m_bH->visible())
        {
            LocalPlayerKeys
                .bKeys[ePadKeys::KEY_CTRL_BACK] = true;
        }
    });


    m_bY->setCallback([m_bY]()
    {
        if (m_bY->visible())
        {
            LocalPlayerKeys
                .bKeys[ePadKeys::KEY_YES] = true;
        }
    });


    m_bN->setCallback([m_bN]()
    {
        if (m_bN->visible())
        {
            LocalPlayerKeys
                .bKeys[ePadKeys::KEY_NO] = true;
        }
    });


    m_bF->setCallback([m_bF]()
    {
        if (m_bF->visible())
        {
            LocalPlayerKeys
                .bKeys[ePadKeys::KEY_SECONDARY_ATTACK] = true;
        }
    });


    m_bP->setCallback([m_bP]()
    {
        if (m_bP->visible())
        {
            LocalPlayerKeys
                .bKeys[ePadKeys::KEY_SUBMISSION] = true;
        }
    });


    /*
     * EXISTING PASSENGER LOGIC
     *
     * G button -> bNeedEnterVehicle
     * Native passenger entry remains untouched.
     */
    m_bG->setCallback([this]()
    {
        if (m_bG->visible())
        {
            bNeedEnterVehicle = true;
        }
    });


    m_bGPS->setCallback([]()
    {
        if (pNetGame)
        {
            pNetGame->SendChatCommand("/gps");
        }
    });


    m_bD->setCallback([]()
    {
        LocalPlayerKeys
            .bKeys[ePadKeys::KEY_SUBMISSION] = true;
    });


    m_bUSE->setCallback([]()
    {
        LocalPlayerKeys
            .bKeys[ePadKeys::KEY_ANALOG_LEFT] = true;
    });


    m_b2->setCallback([m_b2]()
    {
        if (m_b2->visible())
        {
            LocalPlayerKeys
                .bKeys[ePadKeys::KEY_SUBMISSION] = true;
        }
    });

    //==================================================
    // Children
    //==================================================

    this->addChild(m_bClose);

    //this->addChild(m_bBind);

    this->addChild(m_bTab);

    this->addChild(m_bAlt);

    this->addChild(m_bEsc);

    this->addChild(m_bSV);

    this->addChild(m_bH);

    this->addChild(m_bF);

    //if (Server == 10)
    //    this->addChild(m_bP);

    this->addChild(m_bY);

    this->addChild(m_bN);

    //if (Server == 24)
    //    this->addChild(m_bD);

    //if (Server == 24)
    //    this->addChild(m_bUSE);

    // Existing passenger button
    this->addChild(m_bG);

    this->addChild(m_bEngine);
    this->addChild(m_bLock);
    this->addChild(m_bLights);
    this->addChild(m_speedo);
    this->addChild(m_bInteract);
    this->addChild(m_bIndLeft);
    this->addChild(m_bIndRight);

    //this->addChild(m_bFOOD);

    //if (Server == 21)
    //    this->addChild(m_bGPS);

    this->addChild(m_b2);

    this->addChild(m_bOpen);
}


//======================================================
// Layout
//======================================================

void ButtonPanel::performLayout()
{
    Layout::performLayout();

    if (m_bAlt)
    {
        m_bAlt->setVisible(true);
    }

    if (m_bOpen && m_bTab)
    {
        m_bOpen->setPosition(
            ImVec2(15.0f, 15.0f)
        );

        ImVec2 openPos =
            m_bOpen->position();

        ImVec2 openSize =
            m_bOpen->size();

        m_bTab->setPosition(
            ImVec2(
                openPos.x + openSize.x + 10.0f,
                openPos.y
            )
        );
    }

    /*
     * Existing passenger button size and position.
     *
     * This is the first test position.
     */
    if (m_bG)
    {
        m_bG->setFixedSize(
            ImVec2(105.0f, 105.0f)
            );

        m_bG->setPosition(
            ImVec2(1925.0f, 215.0f)
            );
    }

    // Bottom-right cluster: LIGHTS | ENGINE | LOCK above the speedometer
    if (m_bLights)
    {
        m_bLights->setFixedSize(ImVec2(70.0f, 70.0f));
        m_bLights->setPosition(ImVec2(740.0f, 585.0f));
    }
    if (m_bIndLeft)
    {
        m_bIndLeft->setFixedSize(ImVec2(70.0f, 70.0f));
        m_bIndLeft->setPosition(ImVec2(640.0f, 585.0f));
    }
    if (m_bIndRight)
    {
        m_bIndRight->setFixedSize(ImVec2(70.0f, 70.0f));
        m_bIndRight->setPosition(ImVec2(1385.0f, 585.0f));
    }
    if (m_bEngine)
    {
        m_bEngine->setFixedSize(ImVec2(70.0f, 70.0f));
        m_bEngine->setPosition(ImVec2(1195.0f, 585.0f));
    }
    if (m_bLock)
    {
        m_bLock->setFixedSize(ImVec2(70.0f, 70.0f));
        m_bLock->setPosition(ImVec2(1285.0f, 585.0f));
    }
    if (m_speedo)
    {
        m_speedo->setPosition(ImVec2(985.0f, 585.0f));
    }
}


//======================================================
// Existing passenger button visibility
//======================================================

void ButtonPanel::draw(ImGuiRenderer* renderer)
{
    Widget::draw(renderer);

    if (!m_bEngine || !m_bEngine->visible() || !pNetGame) return;

    float health = 1000.0f;
    CPlayerPool* playerPool = pNetGame->GetPlayerPool();
    CLocalPlayer* localPlayer = playerPool ? playerPool->GetLocalPlayer() : nullptr;
    CPlayerPed* playerPed = localPlayer ? localPlayer->GetPlayerPed() : nullptr;
    CVehicle* vehicle = playerPed ? playerPed->GetCurrentVehicle() : nullptr;
    if (vehicle) health = vehicle->GetHealth();
    if (health < 0.0f) health = 0.0f;
    if (health > 1000.0f) health = 1000.0f;

    ImVec2 origin = absolutePosition();
    ImColor gold(0xFF, 0xD5, 0x4A);
    ImColor white(0xFF, 0xFF, 0xFF);
    ImColor dim(0x55, 0x55, 0x55, 0xCC);

    auto drawGauge = [&](ImVec2 c, float r, float frac, ImColor color, int icon)
    {
        if (frac < 0.0f) frac = 0.0f;
        if (frac > 1.0f) frac = 1.0f;
        // background ring
        ImVec2 prev;
        for (int i = 0; i <= 40; i++)
        {
            float a = -2.356f + (float)i / 40.0f * 4.712f;
            ImVec2 pt(c.x + cosf(a) * r, c.y + sinf(a) * r);
            if (i > 0) renderer->drawLine(prev, pt, dim, 6.0f);
            prev = pt;
        }
        // filled arc
        int steps = (int)(40.0f * frac);
        for (int i = 0; i <= steps; i++)
        {
            float a = -2.356f + (float)i / 40.0f * 4.712f;
            ImVec2 pt(c.x + cosf(a) * r, c.y + sinf(a) * r);
            if (i > 0) renderer->drawLine(prev, pt, color, 6.0f);
            prev = pt;
        }
        if (icon == 1)
        {
            // fuel pump
            renderer->drawRect(ImVec2(c.x - 10, c.y - 14), ImVec2(c.x + 6, c.y + 14),
                               white, false, 2.0f, 3.0f);
            renderer->drawRect(ImVec2(c.x - 6, c.y - 10), ImVec2(c.x + 2, c.y - 2),
                               white, true, 1.0f);
            renderer->drawLine(ImVec2(c.x + 6, c.y - 8), ImVec2(c.x + 13, c.y - 14),
                               white, 3.0f);
            renderer->drawLine(ImVec2(c.x + 13, c.y - 14), ImVec2(c.x + 13, c.y + 6),
                               white, 3.0f);
        }
        else
        {
            // health cross
            renderer->drawRect(ImVec2(c.x - 4, c.y - 14), ImVec2(c.x + 4, c.y + 14),
                               white, true, 2.0f);
            renderer->drawRect(ImVec2(c.x - 14, c.y - 4), ImVec2(c.x + 14, c.y + 4),
                               white, true, 2.0f);
        }
    };

    float fuelFrac = m_fuel / 100.0f;
    drawGauge(origin + ImVec2(885.0f, 620.0f), 42.0f, fuelFrac,
              fuelFrac < 0.15f ? ImColor(0xE0, 0x30, 0x30) : gold, 1);
    float hpFrac = health / 1000.0f;
    drawGauge(origin + ImVec2(1135.0f, 620.0f), 42.0f, hpFrac,
              hpFrac < 0.3f ? ImColor(0xE0, 0x30, 0x30)
                            : ImColor(0x3D, 0xD6, 0x6B), 2);

    // Indicator blink coronas on every vehicle with an active indicator
    if ((GetTickCount() / 500) % 2 == 0 && pNetGame->GetVehiclePool())
    {
        for (int vid = 1; vid < 2000; vid++)
        {
            int state = m_indicators[vid];
            if (state == 0) continue;
            CVehicle* veh = pNetGame->GetVehiclePool()->GetAt(vid);
            if (!veh || !veh->m_pVehicle) continue;
            auto* modelInfo = CModelInfo::GetVehicleModelInfo(veh->m_pVehicle->m_nModelIndex);
            if (!modelInfo || !modelInfo->m_pVehicleStruct) continue;
            CVector dummy = modelInfo->m_pVehicleStruct->m_avDummyPos[0];
            for (int side = 0; side < 2; side++)
            {
                bool left = (side == 0);
                if (state == 1 && !left) continue;
                if (state == 2 && left) continue;
                CVector v = dummy;
                if (left) v.x = -fabsf(v.x); else v.x = fabsf(v.x);
                CCoronas::RegisterCorona(
                    (uintptr)&veh->m_pVehicle->m_placement.m_vPosn.y + 100 + side,
                    veh->m_pVehicle,
                    255, 140, 0, 220,
                    &v, 0.55f, 70.f,
                    eCoronaType::CORONATYPE_HEADLIGHT,
                    eCoronaFlareType::FLARETYPE_NONE,
                    false, false, 0, 0.0f, false, 0, 0, 15.0f, false, false);
            }
        }
    }

    // Speed number only, big; small KM/H below
    char buf[16];
    snprintf(buf, sizeof(buf), "%d", m_speed);
    float numSize = UISettings::fontSize() * 1.15f;
    ImVec2 numPos = origin + ImVec2(1010.0f, 585.0f);
    // rough centering by digit count
    int digits = (int)strlen(buf);
    numPos.x -= digits * numSize * 0.28f;
    renderer->drawText(numPos, white, buf, true, numSize);
    renderer->drawText(origin + ImVec2(985.0f, 585.0f + numSize + 2.0f),
                       gold, "KM/H", true, UISettings::fontSize() / 3);
}

void ButtonPanel::updateVehiclePassengerButton()
{
    // Lower vehicle camera height (lowest mobile setting)
    CMobileSettings::ms_MobileSettings[MS_CamHeight].value =
        CMobileSettings::ms_MobileSettings[MS_CamHeight].min;
    if (m_speedo) m_speedo->setVisible(false);
    bool showPassengerButton = false;

    if (pNetGame)
    {
        CPlayerPool* playerPool =
            pNetGame->GetPlayerPool();

        if (playerPool)
        {
            CLocalPlayer* localPlayer =
                playerPool->GetLocalPlayer();

            if (localPlayer)
            {
                CPlayerPed* playerPed =
                    localPlayer->GetPlayerPed();

                /*
                 * Passenger button only appears
                 * while the player is on foot.
                 */
                if (playerPed &&
                    !playerPed->IsInVehicle())
                {
                    CVehiclePool* vehiclePool =
                        pNetGame->GetVehiclePool();

                    if (vehiclePool)
                    {
                        VEHICLEID vehicleId =
                            vehiclePool->
                            FindNearestToLocalPlayerPed();

                        if (vehicleId != INVALID_VEHICLE_ID)
                        {
                            CVehicle* vehicle =
                                vehiclePool->GetAt(
                                    vehicleId
                                );

                            if (vehicle &&
                                vehicle->m_pVehicle)
                            {
                                float distance =
                                    vehicle->m_pVehicle->
                                    GetDistanceFromLocalPlayerPed();

                                /*
                                 * Same proximity logic
                                 * used by passenger entry.
                                 */
                                if (distance <= 8.0f)
                                {
                                    showPassengerButton = true;
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (m_bG)
    {
        m_bG->setVisible(
            showPassengerButton
        );
    }
    if (m_bInteract)
    {
        m_bInteract->setVisible(showPassengerButton);
        if (showPassengerButton)
        {
            m_bInteract->setFixedSize(ImVec2(90.0f, 90.0f));
            m_bInteract->setPosition(ImVec2(1925.0f, 335.0f)); // below passenger door button
        }
    }

    // ENGINE button: only while the local player is driving.
    bool showEngineButton = false;
    if (pNetGame)
    {
        CPlayerPool* playerPool = pNetGame->GetPlayerPool();
        if (playerPool)
        {
            CLocalPlayer* localPlayer = playerPool->GetLocalPlayer();
            if (localPlayer)
            {
                CPlayerPed* playerPed = localPlayer->GetPlayerPed();
                if (playerPed && playerPed->IsInVehicle())
                {
                    // Show while in any vehicle seat; the server
                    // commands themselves check for the driver.
                    showEngineButton = true;
                }
            }
        }
    }

    if (m_bEngine)
    {
        m_bEngine->setVisible(showEngineButton);
    }
    if (m_bLock)
    {
        m_bLock->setVisible(showEngineButton);
        m_bIndLeft->setVisible(showEngineButton);
        m_bIndRight->setVisible(showEngineButton);
    }
    if (m_bLights)
    {
        m_bLights->setVisible(showEngineButton);
    }
    if (showEngineButton)
    {
        if (m_bLights) { m_bLights->setFixedSize(ImVec2(70.0f, 70.0f)); m_bLights->setPosition(ImVec2(740.0f, 585.0f)); }
        if (m_bEngine) { m_bEngine->setFixedSize(ImVec2(70.0f, 70.0f)); m_bEngine->setPosition(ImVec2(1195.0f, 585.0f)); }
        if (m_bLock)   { m_bLock->setFixedSize(ImVec2(70.0f, 70.0f));   m_bLock->setPosition(ImVec2(1285.0f, 585.0f)); }
        if (m_speedo)  { m_speedo->setPosition(ImVec2(985.0f, 585.0f)); }
    }
    if (m_speedo)
    {
        m_speedo->setVisible(false); // speed drawn manually in draw()
        if (showEngineButton && pNetGame)
        {
            CPlayerPool* playerPool = pNetGame->GetPlayerPool();
            CLocalPlayer* localPlayer =
                playerPool ? playerPool->GetLocalPlayer() : nullptr;
            CPlayerPed* playerPed =
                localPlayer ? localPlayer->GetPlayerPed() : nullptr;
            CVehicle* vehicle =
                playerPed ? playerPed->GetCurrentVehicle() : nullptr;
            if (vehicle && vehicle->m_pVehicle)
            {
                float speed =
                    vehicle->m_pVehicle->GetMoveSpeed().Magnitude() * 180.0f;
                m_speed = (int)speed;
                m_speedo->performLayout();
            }
        }
    }
}
