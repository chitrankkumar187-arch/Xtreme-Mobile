#pragma once

class ButtonPanel : public Layout
{
public:
    ButtonPanel();

    void performLayout() override;
    void draw(ImGuiRenderer* renderer) override;

    // Fuel % synced from the server via hidden [BVFUEL] messages
    float m_fuel = 100.0f;
    int m_speed = 0;
    int m_indicators[2000] = {}; // vehicleid -> 0 off, 1 left, 2 right, 3 hazard

    // Updates the existing G passenger button.
    void updateVehiclePassengerButton();

    CButton* m_bH;
    OButton* m_bOpen;
    Button* m_bTab;
    Button* m_bAlt;
    Button* m_bSV;

private:
    CButton* m_bG;
    CButton* m_bEngine;
    CButton* m_bLock;
    CButton* m_bLights;
    CButton* m_bInteract;
    CButton* m_bIndLeft;
    CButton* m_bIndRight;
    Label* m_speedo;

    Button* m_bY;
    Button* m_bN;
};
