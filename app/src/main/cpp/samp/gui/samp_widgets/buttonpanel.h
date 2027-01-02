#pragma once

class ButtonPanel : public Layout
{
public:
    ButtonPanel();

    void performLayout() override;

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
    Label* m_speedo;

    Button* m_bY;
    Button* m_bN;
};
