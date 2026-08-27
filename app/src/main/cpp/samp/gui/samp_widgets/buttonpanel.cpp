#include "main.h"
#include "gui/gui.h"
#include "game/game.h"
#include "net/netgame.h"
#include "net/localplayer.h"
#include "playertablist.h"

extern UI* pUI;
extern CNetGame* pNetGame;
extern CGame* pGame;

bool bNeedEnterVehicle = false;
bool OpenButton = false;
int Tab = 0;

ButtonPanel::ButtonPanel()
    : Layout(Orientation::HORIZONTAL)
{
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

    /*
     * EXISTING PASSENGER BUTTON
     */
    m_bG =
        new CButton(
            "G",
            UISettings::fontSize() / 2
        );

    /*
     * Load the EXISTING gtexture from the SAMP
     * texture database.
     */
    RwTexture* passengerTexture =
        (RwTexture*)CUtil::LoadTextureFromDB(
            "samp",
            "gtexture"
        );

    m_bG->setTexture(passengerTexture);

    /*
     * Hide "G" text and use gtexture instead.
     */
    m_bG->setTextureMode(true);

    /*
     * Allow this button to be rendered while
     * the expandable button panel is closed.
     */
    m_bG->setAVisible(true);

    /*
     * Initially hidden.
     * game.cpp will update this every frame.
     */
    m_bG->setVisible(false);


    //================ Callbacks =================//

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
            LocalPlayerKeys
                .bKeys[ePadKeys::KEY_WALK] = true;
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
     * EXISTING PASSENGER LOGIC.
     *
     * We are NOT creating another passenger
     * system here.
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
            pNetGame->SendChatCommand("/gps");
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


    //================ Children =================//

    this->addChild(m_bClose);
    this->addChild(m_bTab);
    this->addChild(m_bAlt);
    this->addChild(m_bEsc);
    this->addChild(m_bSV);
    this->addChild(m_bH);
    this->addChild(m_bF);
    this->addChild(m_bY);
    this->addChild(m_bN);

    /*
     * Existing passenger button.
     */
    this->addChild(m_bG);

    this->addChild(m_b2);
    this->addChild(m_bOpen);
}


/*
 * Normal layout + passenger button position.
 */
void ButtonPanel::performLayout()
{
    Layout::performLayout();

    if (m_bAlt)
        m_bAlt->setVisible(true);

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
     * Passenger button size.
     *
     * We set this AFTER Layout::performLayout()
     * so the hidden "G" label cannot determine
     * the button size.
     */
    if (m_bG)
    {
        m_bG->setFixedSize(
            ImVec2(105.0f, 105.0f)
        );

        /*
         * Approximate logical 1920x1080 position:
         *
         * Existing GTA drive button is on the
         * lower-right side.
         *
         * Put passenger button immediately
         * to its left.
         */
        m_bG->setPosition(
            ImVec2(1690.0f, 430.0f)
        );
    }
}


/*
 * Existing G button:
 *
 * Vehicle nearby  -> visible
 * Vehicle far     -> hidden
 * Already inside  -> hidden
 */
void ButtonPanel::updateVehiclePassengerButton()
{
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
                 * Only show on foot.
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
}
