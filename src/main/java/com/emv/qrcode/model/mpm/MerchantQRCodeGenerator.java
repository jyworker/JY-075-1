/*
 * Copyright 2019 the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.emv.qrcode.model.mpm;

import java.io.Serializable;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

import org.apache.commons.lang3.StringUtils;

import com.emv.qrcode.core.CRC;
import com.emv.qrcode.core.isos.Country;
import com.emv.qrcode.core.isos.Currency;
import com.emv.qrcode.core.model.mpm.TagLengthString;
import com.emv.qrcode.model.mpm.constants.MerchantPresentedModeCodes;

import lombok.Getter;

/**
 * A simplified generator for creating EMV Merchant Presented Mode (MPM) QR codes.
 * This class provides a fluent Builder API to easily construct compliant QR code
 * data with automatic CRC-16/CCITT-FALSE checksum calculation.
 *
 * <p>Basic usage example:</p>
 * <pre>{@code
 * MerchantQRCodeGenerator generator = MerchantQRCodeGenerator.builder()
 *     .merchantName("My Store")
 *     .countryCode(Country.CN)
 *     .currency(Currency.CNY)
 *     .transactionAmount(new BigDecimal("100.00"))
 *     .merchantCategoryCode("4111")
 *     .build();
 *
 * String qrCodeData = generator.toString();
 * }</pre>
 *
 * @see <a href="https://www.emvco.com/specifications/">EMVCo QR Code Specification</a>
 * @see MerchantPresentedMode
 */
@Getter
public class MerchantQRCodeGenerator implements Serializable {

  private static final long serialVersionUID = 1L;

  private final TagLengthString payloadFormatIndicator;
  private final TagLengthString pointOfInitiationMethod;
  private final TagLengthString merchantCategoryCode;
  private final TagLengthString transactionCurrency;
  private final TagLengthString transactionAmount;
  private final TagLengthString countryCode;
  private final TagLengthString merchantName;
  private final TagLengthString merchantCity;
  private final TagLengthString postalCode;
  private final AdditionalDataFieldTemplate additionalDataField;

  private MerchantQRCodeGenerator(final Builder builder) {
    this.payloadFormatIndicator = builder.payloadFormatIndicator;
    this.pointOfInitiationMethod = builder.pointOfInitiationMethod;
    this.merchantCategoryCode = builder.merchantCategoryCode;
    this.transactionCurrency = builder.transactionCurrency;
    this.transactionAmount = builder.transactionAmount;
    this.countryCode = builder.countryCode;
    this.merchantName = builder.merchantName;
    this.merchantCity = builder.merchantCity;
    this.postalCode = builder.postalCode;
    this.additionalDataField = builder.additionalDataField;
  }

  /**
   * Creates a new Builder instance for constructing a MerchantQRCodeGenerator.
   *
   * @return a new Builder instance
   */
  public static Builder builder() {
    return new Builder();
  }

  /**
   * Converts the QR code data to a hexadecimal string representation.
   *
   * @return the hexadecimal encoded string
   */
  public String toHex() {
    final byte[] bytes = toString().getBytes(StandardCharsets.UTF_8);
    final StringBuilder sb = new StringBuilder();
    for (final byte b : bytes) {
      sb.append(String.format("%02X", b));
    }
    return sb.toString();
  }

  /**
   * Converts the QR code data to a Base64 encoded string.
   *
   * @return the Base64 encoded string
   */
  public String toBase64() {
    return java.util.Base64.getEncoder().encodeToString(toString().getBytes(StandardCharsets.UTF_8));
  }

  /**
   * Generates the complete TLV formatted string with CRC-16/CCITT-FALSE checksum.
   * The checksum is automatically calculated and appended at the end.
   *
   * @return the complete TLV string with CRC checksum
   */
  @Override
  public String toString() {
    final String dataWithoutCrc = toStringWithoutCrc();

    if (StringUtils.isBlank(dataWithoutCrc)) {
      return StringUtils.EMPTY;
    }

    final int crc16 = CRC.crc16(dataWithoutCrc.getBytes(StandardCharsets.UTF_8));
    return dataWithoutCrc + String.format("%04X", crc16);
  }

  /**
   * Returns the TLV string representation without the CRC checksum.
   *
   * @return the TLV string without CRC
   */
  public String toStringWithoutCrc() {
    final StringBuilder sb = new StringBuilder();

    Optional.ofNullable(payloadFormatIndicator).ifPresent(tlv -> sb.append(tlv.toString()));
    Optional.ofNullable(pointOfInitiationMethod).ifPresent(tlv -> sb.append(tlv.toString()));
    Optional.ofNullable(merchantCategoryCode).ifPresent(tlv -> sb.append(tlv.toString()));
    Optional.ofNullable(transactionCurrency).ifPresent(tlv -> sb.append(tlv.toString()));
    Optional.ofNullable(transactionAmount).ifPresent(tlv -> sb.append(tlv.toString()));
    Optional.ofNullable(countryCode).ifPresent(tlv -> sb.append(tlv.toString()));
    Optional.ofNullable(merchantName).ifPresent(tlv -> sb.append(tlv.toString()));
    Optional.ofNullable(merchantCity).ifPresent(tlv -> sb.append(tlv.toString()));
    Optional.ofNullable(postalCode).ifPresent(tlv -> sb.append(tlv.toString()));
    Optional.ofNullable(additionalDataField).ifPresent(tlv -> sb.append(tlv.toString()));

    final String content = sb.toString();

    if (StringUtils.isBlank(content)) {
      return StringUtils.EMPTY;
    }

    sb.append(String.format("%s%s", MerchantPresentedModeCodes.ID_CRC, "04"));

    return sb.toString();
  }

  /**
   * Builder class for constructing MerchantQRCodeGenerator instances with a fluent API.
   */
  public static class Builder {

    private TagLengthString payloadFormatIndicator;
    private TagLengthString pointOfInitiationMethod;
    private TagLengthString merchantCategoryCode;
    private TagLengthString transactionCurrency;
    private TagLengthString transactionAmount;
    private TagLengthString countryCode;
    private TagLengthString merchantName;
    private TagLengthString merchantCity;
    private TagLengthString postalCode;
    private AdditionalDataFieldTemplate additionalDataField;

    private Builder() {
      this.payloadFormatIndicator = new TagLengthString(
          MerchantPresentedModeCodes.ID_PAYLOAD_FORMAT_INDICATOR, "01");
    }

    /**
     * Sets the payload format indicator. Default is "01".
     *
     * @param value the payload format indicator version
     * @return this Builder instance
     */
    public Builder payloadFormatIndicator(final String value) {
      this.payloadFormatIndicator = new TagLengthString(
          MerchantPresentedModeCodes.ID_PAYLOAD_FORMAT_INDICATOR, value);
      return this;
    }

    /**
     * Sets the point of initiation method.
     * "11" for static QR code, "12" for dynamic QR code.
     *
     * @param value the point of initiation method ("11" or "12")
     * @return this Builder instance
     */
    public Builder pointOfInitiationMethod(final String value) {
      this.pointOfInitiationMethod = new TagLengthString(
          MerchantPresentedModeCodes.ID_POINT_OF_INITIATION_METHOD, value);
      return this;
    }

    /**
     * Sets the merchant category code (MCC).
     *
     * @param value the 4-digit merchant category code
     * @return this Builder instance
     */
    public Builder merchantCategoryCode(final String value) {
      this.merchantCategoryCode = new TagLengthString(
          MerchantPresentedModeCodes.ID_MERCHANT_CATEGORY_CODE, value);
      return this;
    }

    /**
     * Sets the transaction currency using ISO 4217 currency code.
     *
     * @param currency the Currency enum value
     * @return this Builder instance
     */
    public Builder currency(final Currency currency) {
      this.transactionCurrency = new TagLengthString(
          MerchantPresentedModeCodes.ID_TRANSACTION_CURRENCY, currency.getNumber());
      return this;
    }

    /**
     * Sets the transaction currency using ISO 4217 numeric code string.
     *
     * @param currencyCode the ISO 4217 numeric currency code
     * @return this Builder instance
     * @throws IllegalArgumentException if the currency code is invalid
     */
    public Builder currency(final String currencyCode) {
      final Currency currency = Currency.entryOf(currencyCode);
      if (currency == null) {
        throw new IllegalArgumentException("Invalid currency code: " + currencyCode);
      }
      return currency(currency);
    }

    /**
     * Sets the transaction amount.
     *
     * @param amount the transaction amount
     * @return this Builder instance
     */
    public Builder transactionAmount(final BigDecimal amount) {
      if (amount != null) {
        this.transactionAmount = new TagLengthString(
            MerchantPresentedModeCodes.ID_TRANSACTION_AMOUNT, amount.toPlainString());
      }
      return this;
    }

    /**
     * Sets the transaction amount as a string.
     *
     * @param amount the transaction amount string
     * @return this Builder instance
     */
    public Builder transactionAmount(final String amount) {
      this.transactionAmount = new TagLengthString(
          MerchantPresentedModeCodes.ID_TRANSACTION_AMOUNT, amount);
      return this;
    }

    /**
     * Sets the country code using ISO 3166-1 country enum.
     *
     * @param country the Country enum value
     * @return this Builder instance
     */
    public Builder countryCode(final Country country) {
      this.countryCode = new TagLengthString(
          MerchantPresentedModeCodes.ID_COUNTRY_CODE, country.getAlpha2());
      return this;
    }

    /**
     * Sets the country code using ISO 3166-1 alpha-2 country code.
     *
     * @param countryCode the ISO 3166-1 alpha-2 country code
     * @return this Builder instance
     * @throws IllegalArgumentException if the country code is invalid
     */
    public Builder countryCode(final String countryCode) {
      final Country country = Country.entryOf(countryCode);
      if (country == null) {
        throw new IllegalArgumentException("Invalid country code: " + countryCode);
      }
      return countryCode(country);
    }

    /**
     * Sets the merchant name.
     *
     * @param name the merchant name
     * @return this Builder instance
     */
    public Builder merchantName(final String name) {
      this.merchantName = new TagLengthString(
          MerchantPresentedModeCodes.ID_MERCHANT_NAME, name);
      return this;
    }

    /**
     * Sets the merchant city.
     *
     * @param city the merchant city
     * @return this Builder instance
     */
    public Builder merchantCity(final String city) {
      this.merchantCity = new TagLengthString(
          MerchantPresentedModeCodes.ID_MERCHANT_CITY, city);
      return this;
    }

    /**
     * Sets the postal code.
     *
     * @param code the postal code
     * @return this Builder instance
     */
    public Builder postalCode(final String code) {
      this.postalCode = new TagLengthString(
          MerchantPresentedModeCodes.ID_POSTAL_CODE, code);
      return this;
    }

    /**
     * Sets the additional data field template with a pre-configured
     * AdditionalDataFieldTemplate instance.
     *
     * @param additionalDataField the additional data field template
     * @return this Builder instance
     */
    public Builder additionalDataField(final AdditionalDataFieldTemplate additionalDataField) {
      this.additionalDataField = additionalDataField;
      return this;
    }

    /**
     * Sets the additional data field using a fluent AdditionalDataBuilder.
     *
     * @param builderConsumer a consumer that configures the AdditionalDataBuilder
     * @return this Builder instance
     */
    public Builder additionalDataField(
        final java.util.function.Consumer<AdditionalDataBuilder> builderConsumer) {
      final AdditionalDataBuilder adBuilder = new AdditionalDataBuilder();
      builderConsumer.accept(adBuilder);
      this.additionalDataField = adBuilder.build();
      return this;
    }

    /**
     * Builds a new MerchantQRCodeGenerator instance with the configured values.
     *
     * @return a new MerchantQRCodeGenerator instance
     */
    public MerchantQRCodeGenerator build() {
      return new MerchantQRCodeGenerator(this);
    }

  }

  /**
   * Builder for constructing Additional Data Field with a fluent API.
   */
  public static class AdditionalDataBuilder {

    private final AdditionalDataField value = new AdditionalDataField();

    /**
     * Sets the bill number.
     *
     * @param billNumber the bill number
     * @return this AdditionalDataBuilder instance
     */
    public AdditionalDataBuilder billNumber(final String billNumber) {
      value.setBillNumber(billNumber);
      return this;
    }

    /**
     * Sets the mobile number.
     *
     * @param mobileNumber the mobile number
     * @return this AdditionalDataBuilder instance
     */
    public AdditionalDataBuilder mobileNumber(final String mobileNumber) {
      value.setMobileNumber(mobileNumber);
      return this;
    }

    /**
     * Sets the store label.
     *
     * @param storeLabel the store label
     * @return this AdditionalDataBuilder instance
     */
    public AdditionalDataBuilder storeLabel(final String storeLabel) {
      value.setStoreLabel(storeLabel);
      return this;
    }

    /**
     * Sets the loyalty number.
     *
     * @param loyaltyNumber the loyalty number
     * @return this AdditionalDataBuilder instance
     */
    public AdditionalDataBuilder loyaltyNumber(final String loyaltyNumber) {
      value.setLoyaltyNumber(loyaltyNumber);
      return this;
    }

    /**
     * Sets the reference label.
     *
     * @param referenceLabel the reference label
     * @return this AdditionalDataBuilder instance
     */
    public AdditionalDataBuilder referenceLabel(final String referenceLabel) {
      value.setReferenceLabel(referenceLabel);
      return this;
    }

    /**
     * Sets the customer label.
     *
     * @param customerLabel the customer label
     * @return this AdditionalDataBuilder instance
     */
    public AdditionalDataBuilder customerLabel(final String customerLabel) {
      value.setCustomerLabel(customerLabel);
      return this;
    }

    /**
     * Sets the terminal label.
     *
     * @param terminalLabel the terminal label
     * @return this AdditionalDataBuilder instance
     */
    public AdditionalDataBuilder terminalLabel(final String terminalLabel) {
      value.setTerminalLabel(terminalLabel);
      return this;
    }

    /**
     * Sets the purpose of transaction.
     *
     * @param purposeTransaction the purpose of transaction
     * @return this AdditionalDataBuilder instance
     */
    public AdditionalDataBuilder purposeTransaction(final String purposeTransaction) {
      value.setPurposeTransaction(purposeTransaction);
      return this;
    }

    /**
     * Sets the additional consumer data request.
     *
     * @param additionalConsumerDataRequest the additional consumer data request
     * @return this AdditionalDataBuilder instance
     */
    public AdditionalDataBuilder additionalConsumerDataRequest(
        final String additionalConsumerDataRequest) {
      value.setAdditionalConsumerDataRequest(additionalConsumerDataRequest);
      return this;
    }

    /**
     * Sets the merchant tax ID.
     *
     * @param merchantTaxId the merchant tax ID
     * @return this AdditionalDataBuilder instance
     */
    public AdditionalDataBuilder merchantTaxId(final String merchantTaxId) {
      value.setMerchantTaxId(merchantTaxId);
      return this;
    }

    /**
     * Sets the merchant channel.
     *
     * @param merchantChannel the merchant channel
     * @return this AdditionalDataBuilder instance
     */
    public AdditionalDataBuilder merchantChannel(final String merchantChannel) {
      value.setMerchantChannel(merchantChannel);
      return this;
    }

    /**
     * Builds the AdditionalDataFieldTemplate.
     *
     * @return the configured AdditionalDataFieldTemplate
     */
    public AdditionalDataFieldTemplate build() {
      final AdditionalDataFieldTemplate template = new AdditionalDataFieldTemplate();
      template.setValue(value);
      return template;
    }

  }

}
