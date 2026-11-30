package br.com.projeto.solicitacoes.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

@Embeddable
public class SoftwareItem {
    @Column(nullable = false, length = 200) private String name;
    @Column(nullable = false, length = 2048) private String downloadUrl;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private SoftwareLicenseType licenseType;
    @Column(nullable = false, length = 2000) private String pedagogicalObjective;

    protected SoftwareItem() { }
    public SoftwareItem(String name, String downloadUrl, SoftwareLicenseType licenseType, String pedagogicalObjective) {
        this.name = name; this.downloadUrl = downloadUrl; this.licenseType = licenseType;
        this.pedagogicalObjective = pedagogicalObjective;
    }
    public String getName() { return name; }
    public String getDownloadUrl() { return downloadUrl; }
    public SoftwareLicenseType getLicenseType() { return licenseType; }
    public String getPedagogicalObjective() { return pedagogicalObjective; }
}
