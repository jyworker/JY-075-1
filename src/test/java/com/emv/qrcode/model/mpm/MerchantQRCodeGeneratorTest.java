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

import static org.hamcrest.CoreMatchers.equalTo;
import static org.hamcrest.CoreMatchers.notNullValue;
import static org.hamcrest.MatcherAssert.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;

import org.apache.commons.codec.binary.Base64;
import org.apache.commons.codec.binary.Hex;
import org.apache.commons.lang3.StringUtils;
import org.junit.jupiter.api.Test;

import com.emv.qrcode.core.CRC;
import com.emv.qrcode.core.exception.PresentedModeException;
import com.emv.qrcode.core.isos.Country;
import com.emv.qrcode.core.isos.Currency;
import com.emv.qrcode.decoder.mpm.DecoderMpm;

// @formatter:off
class MerchantQRCodeGeneratorTest {

  @Test
  void testBasicQRCodeGeneration() throws PresentedModeException {
    final MerchantQRCodeGenerator generator = MerchantQRCodeGenerator.builder()
        .merchantName("BEST TRANSPORT")
        .countryCode(Country.CN)
        .currency(Currency.CNY)
        .transactionAmount(new BigDecimal("23.72"))
        .merchantCategoryCode("4111")
        .merchantCity("BEIJING")
        .postalCode("1234567")
        .pointOfInitiationMethod("11")
        .build();

    final String result = generator.toString();

    assertThat(result, notNullValue());
    assertThat(StringUtils.isNotBlank(result), equalTo(true));

    final MerchantPresentedMode decoded = DecoderMpm.decode(result, MerchantPresentedMode.class);
    assertThat(decoded, notNullValue());
    assertThat(decoded.getMerchantName().getValue(), equalTo("BEST TRANSPORT"));
    assertThat(decoded.getCountryCode().getValue(), equalTo("CN"));
    assertThat(decoded.getTransactionCurrency().getValue(), equalTo("156"));
    assertThat(decoded.getTransactionAmount().getValue(), equalTo("23.72"));
    assertThat(decoded.getMerchantCategoryCode().getValue(), equalTo("4111"));
    assertThat(decoded.getMerchantCity().getValue(), equalTo("BEIJING"));
    assertThat(decoded.getPostalCode().getValue(), equalTo("1234567"));
    assertThat(decoded.getPointOfInitiationMethod().getValue(), equalTo("11"));
  }

  @Test
  void testCRC16Checksum() {
    final MerchantQRCodeGenerator generator = MerchantQRCodeGenerator.builder()
        .merchantName("Test Store")
        .countryCode(Country.US)
        .currency(Currency.USD)
        .transactionAmount("100.00")
        .merchantCategoryCode("5411")
        .build();

    final String result = generator.toString();
    final String dataWithoutCrc = generator.toStringWithoutCrc();

    assertThat(result.length(), equalTo(dataWithoutCrc.length() + 4));

    final String crcFromResult = result.substring(result.length() - 4);
    final int expectedCrc = CRC.crc16(dataWithoutCrc.getBytes(StandardCharsets.UTF_8));
    final String expectedCrcHex = String.format("%04X", expectedCrc);

    assertThat(crcFromResult, equalTo(expectedCrcHex));
  }

  @Test
  void testAdditionalDataField() throws PresentedModeException {
    final MerchantQRCodeGenerator generator = MerchantQRCodeGenerator.builder()
        .merchantName("My Store")
        .countryCode(Country.CN)
        .currency(Currency.CNY)
        .transactionAmount("99.99")
        .merchantCategoryCode("5812")
        .additionalDataField(ad -> ad
            .billNumber("INV001")
            .mobileNumber("13800138000")
            .storeLabel("Main Store")
            .referenceLabel("REF123")
            .purposeTransaction("Payment"))
        .build();

    final String result = generator.toString();
    final MerchantPresentedMode decoded = DecoderMpm.decode(result, MerchantPresentedMode.class);

    assertThat(decoded.getAdditionalDataField(), notNullValue());
    assertThat(decoded.getAdditionalDataField().getValue().getBillNumber().getValue(), equalTo("INV001"));
    assertThat(decoded.getAdditionalDataField().getValue().getMobileNumber().getValue(), equalTo("13800138000"));
    assertThat(decoded.getAdditionalDataField().getValue().getStoreLabel().getValue(), equalTo("Main Store"));
    assertThat(decoded.getAdditionalDataField().getValue().getReferenceLabel().getValue(), equalTo("REF123"));
    assertThat(decoded.getAdditionalDataField().getValue().getPurposeTransaction().getValue(), equalTo("Payment"));
  }

  @Test
  void testCountryCodeByString() {
    final MerchantQRCodeGenerator generator = MerchantQRCodeGenerator.builder()
        .merchantName("Test")
        .countryCode("JP")
        .currency(Currency.JPY)
        .transactionAmount("1000")
        .merchantCategoryCode("4814")
        .build();

    assertThat(generator.getCountryCode().getValue(), equalTo("JP"));
  }

  @Test
  void testCurrencyByString() {
    final MerchantQRCodeGenerator generator = MerchantQRCodeGenerator.builder()
        .merchantName("Test")
        .countryCode(Country.GB)
        .currency("GBP")
        .transactionAmount("50.00")
        .merchantCategoryCode("4784")
        .build();

    assertThat(generator.getTransactionCurrency().getValue(), equalTo("826"));
  }

  @Test
  void testInvalidCountryCode() {
    assertThrows(IllegalArgumentException.class, () -> {
      MerchantQRCodeGenerator.builder()
          .countryCode("XX")
          .build();
    });
  }

  @Test
  void testInvalidCurrencyCode() {
    assertThrows(IllegalArgumentException.class, () -> {
      MerchantQRCodeGenerator.builder()
          .currency("INVALID")
          .build();
    });
  }

  @Test
  void testTLVFormat() {
    final MerchantQRCodeGenerator generator = MerchantQRCodeGenerator.builder()
        .merchantName("ABC")
        .countryCode(Country.CN)
        .currency(Currency.CNY)
        .transactionAmount("100")
        .merchantCategoryCode("1234")
        .build();

    final String dataWithoutCrc = generator.toStringWithoutCrc();

    assertThat(dataWithoutCrc.startsWith("000201"), equalTo(true));
    assertThat(dataWithoutCrc.contains("52041234"), equalTo(true));
    assertThat(dataWithoutCrc.contains("5303156"), equalTo(true));
    assertThat(dataWithoutCrc.contains("5403100"), equalTo(true));
    assertThat(dataWithoutCrc.contains("5802CN"), equalTo(true));
    assertThat(dataWithoutCrc.contains("5903ABC"), equalTo(true));
    assertThat(dataWithoutCrc.endsWith("6304"), equalTo(true));
  }

  @Test
  void testToHex() throws Exception {
    final MerchantQRCodeGenerator generator = MerchantQRCodeGenerator.builder()
        .merchantName("Test")
        .countryCode(Country.US)
        .currency(Currency.USD)
        .transactionAmount("1.00")
        .merchantCategoryCode("0000")
        .build();

    final String hex = generator.toHex();
    final String decoded = new String(Hex.decodeHex(hex), StandardCharsets.UTF_8);

    assertThat(decoded, equalTo(generator.toString()));
  }

  @Test
  void testToBase64() {
    final MerchantQRCodeGenerator generator = MerchantQRCodeGenerator.builder()
        .merchantName("Test")
        .countryCode(Country.US)
        .currency(Currency.USD)
        .transactionAmount("1.00")
        .merchantCategoryCode("0000")
        .build();

    final String base64 = generator.toBase64();
    final String decoded = new String(Base64.decodeBase64(base64), StandardCharsets.UTF_8);

    assertThat(decoded, equalTo(generator.toString()));
  }

  @Test
  void testOnlyPayloadFormatIndicator() {
    final MerchantQRCodeGenerator generator = MerchantQRCodeGenerator.builder()
        .build();

    final String withoutCrc = generator.toStringWithoutCrc();
    assertThat(withoutCrc, equalTo("0002016304"));

    final String result = generator.toString();
    assertThat(result.startsWith("0002016304"), equalTo(true));
    assertThat(result.length(), equalTo(14));
  }

  @Test
  void testEmptyValuesWhenPayloadFormatIndicatorIsEmpty() {
    final MerchantQRCodeGenerator generator = MerchantQRCodeGenerator.builder()
        .payloadFormatIndicator(StringUtils.EMPTY)
        .build();

    assertThat(generator.toString(), equalTo(StringUtils.EMPTY));
    assertThat(generator.toStringWithoutCrc(), equalTo(StringUtils.EMPTY));
  }

  @Test
  void testDynamicQRCode() throws PresentedModeException {
    final MerchantQRCodeGenerator generator = MerchantQRCodeGenerator.builder()
        .merchantName("Dynamic Merchant")
        .countryCode(Country.CN)
        .currency(Currency.CNY)
        .transactionAmount(new BigDecimal("88.88"))
        .merchantCategoryCode("5999")
        .pointOfInitiationMethod("12")
        .merchantCity("SHANGHAI")
        .build();

    final String result = generator.toString();
    final MerchantPresentedMode decoded = DecoderMpm.decode(result, MerchantPresentedMode.class);

    assertThat(decoded.getPointOfInitiationMethod().getValue(), equalTo("12"));
    assertThat(decoded.getMerchantCity().getValue(), equalTo("SHANGHAI"));
  }

  @Test
  void testAdditionalDataFieldWithTag10And11() throws PresentedModeException {
    final MerchantQRCodeGenerator generator = MerchantQRCodeGenerator.builder()
        .merchantName("Test Store")
        .countryCode(Country.CN)
        .currency(Currency.CNY)
        .transactionAmount("100.00")
        .merchantCategoryCode("5311")
        .additionalDataField(ad -> ad
            .billNumber("BILL001")
            .merchantTaxId("TAX12345")
            .merchantChannel("WEB"))
        .build();

    final String result = generator.toString();
    System.out.println("Generated: " + result);
    System.out.println("AdditionalData raw: " + generator.getAdditionalDataField().getValue().toString());

    final MerchantPresentedMode decoded = DecoderMpm.decode(result, MerchantPresentedMode.class);
    final AdditionalDataField ad = decoded.getAdditionalDataField().getValue();

    assertThat(ad.getBillNumber(), notNullValue());
    assertThat(ad.getBillNumber().getValue(), equalTo("BILL001"));
    assertThat(ad.getMerchantTaxId(), notNullValue());
    assertThat(ad.getMerchantTaxId().getValue(), equalTo("TAX12345"));
    assertThat(ad.getMerchantChannel(), notNullValue());
    assertThat(ad.getMerchantChannel().getValue(), equalTo("WEB"));
  }

  @Test
  void testAdditionalDataFieldTags01To09() throws PresentedModeException {
    final MerchantQRCodeGenerator generator = MerchantQRCodeGenerator.builder()
        .merchantName("Store")
        .countryCode(Country.CN)
        .currency(Currency.CNY)
        .transactionAmount("100")
        .merchantCategoryCode("5311")
        .additionalDataField(ad -> ad
            .billNumber("B001")
            .mobileNumber("123")
            .storeLabel("S001")
            .loyaltyNumber("L001")
            .referenceLabel("R001"))
        .build();

    final String result = generator.toString();
    final MerchantPresentedMode decoded = DecoderMpm.decode(result, MerchantPresentedMode.class);
    final AdditionalDataField ad = decoded.getAdditionalDataField().getValue();

    assertThat(ad.getBillNumber(), notNullValue());
    assertThat(ad.getBillNumber().getValue(), equalTo("B001"));
    assertThat(ad.getMobileNumber(), notNullValue());
    assertThat(ad.getMobileNumber().getValue(), equalTo("123"));
    assertThat(ad.getStoreLabel(), notNullValue());
    assertThat(ad.getStoreLabel().getValue(), equalTo("S001"));
    assertThat(ad.getLoyaltyNumber(), notNullValue());
    assertThat(ad.getLoyaltyNumber().getValue(), equalTo("L001"));
    assertThat(ad.getReferenceLabel(), notNullValue());
    assertThat(ad.getReferenceLabel().getValue(), equalTo("R001"));
  }

  @Test
  void testAllAdditionalDataFields() throws PresentedModeException {
    final MerchantQRCodeGenerator generator = MerchantQRCodeGenerator.builder()
        .merchantName("Store")
        .countryCode(Country.CN)
        .currency(Currency.CNY)
        .transactionAmount("100")
        .merchantCategoryCode("5311")
        .additionalDataField(ad -> ad
            .billNumber("B001")
            .mobileNumber("123")
            .storeLabel("S001")
            .merchantTaxId("T001")
            .merchantChannel("WEB"))
        .build();

    final String result = generator.toString();
    final MerchantPresentedMode decoded = DecoderMpm.decode(result, MerchantPresentedMode.class);
    final AdditionalDataField ad = decoded.getAdditionalDataField().getValue();

    assertThat(ad.getBillNumber(), notNullValue());
    assertThat(ad.getBillNumber().getValue(), equalTo("B001"));
    assertThat(ad.getMobileNumber(), notNullValue());
    assertThat(ad.getMobileNumber().getValue(), equalTo("123"));
    assertThat(ad.getStoreLabel(), notNullValue());
    assertThat(ad.getStoreLabel().getValue(), equalTo("S001"));
    assertThat(ad.getMerchantTaxId(), notNullValue());
    assertThat(ad.getMerchantTaxId().getValue(), equalTo("T001"));
    assertThat(ad.getMerchantChannel(), notNullValue());
    assertThat(ad.getMerchantChannel().getValue(), equalTo("WEB"));
  }

  @Test
  void testPayloadFormatIndicatorCustom() {
    final MerchantQRCodeGenerator generator = MerchantQRCodeGenerator.builder()
        .payloadFormatIndicator("02")
        .merchantName("Test")
        .countryCode(Country.CN)
        .currency(Currency.CNY)
        .transactionAmount("10")
        .merchantCategoryCode("0000")
        .build();

    assertThat(generator.getPayloadFormatIndicator().getValue(), equalTo("02"));
  }

  @Test
  void testNullAmount() {
    final MerchantQRCodeGenerator generator = MerchantQRCodeGenerator.builder()
        .merchantName("Test")
        .countryCode(Country.CN)
        .currency(Currency.CNY)
        .transactionAmount((BigDecimal) null)
        .merchantCategoryCode("0000")
        .build();

    assertThat(generator.getTransactionAmount(), equalTo(null));
  }

  @Test
  void testEMVCoComplianceWithKnownValue() {
    final MerchantQRCodeGenerator generator = MerchantQRCodeGenerator.builder()
        .payloadFormatIndicator("01")
        .pointOfInitiationMethod("11")
        .merchantCategoryCode("4111")
        .currency(Currency.CNY)
        .transactionAmount("23.72")
        .countryCode(Country.CN)
        .merchantName("BEST TRANSPORT")
        .merchantCity("BEIJING")
        .postalCode("1234567")
        .build();

    final String result = generator.toString();
    final String withoutCrc = generator.toStringWithoutCrc();
    final String crc = result.substring(result.length() - 4);

    assertThat(withoutCrc, equalTo("000201010211520441115303156540523.725802CN5914BEST TRANSPORT6007BEIJING610712345676304"));

    final int expectedCrc = CRC.crc16(withoutCrc.getBytes(StandardCharsets.UTF_8));
    assertThat(crc, equalTo(String.format("%04X", expectedCrc)));
  }

}
// @formatter:on
