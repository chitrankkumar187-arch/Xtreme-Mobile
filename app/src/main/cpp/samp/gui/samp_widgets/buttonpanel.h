#pragma once

class ButtonPanel : public Layout
{
public:
    ButtonPanel();

    void performLayout() override;

    // Updates the existing passenger (G) button
    // according to the nearest vehicle.
    void updateVehiclePassengerButton();

    CButton* m_bH;
    OButton* m_bOpen;
    Button* m_bTab;
    Button* m_bAlt;
    Button* m_bSV;

private:
    CButton* m_bG;

    Button* m_bY;
    Button* m_bN;
};
